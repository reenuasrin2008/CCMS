package com.callcenter.service;

import com.callcenter.dto.CallRequest;
import com.callcenter.dto.CallResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.dto.QueueItemResponse;
import com.callcenter.dto.QueueStatusResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.exception.ResourceNotFoundException;
import com.callcenter.model.Agent;
import com.callcenter.model.Availability;
import com.callcenter.model.CallLog;
import com.callcenter.model.CallStatus;
import com.callcenter.queue.CallFifoQueue;
import com.callcenter.repository.AgentRepository;
import com.callcenter.repository.CallLogRepository;
import com.callcenter.repository.CallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class CallQueueService {

    private final CallFifoQueue callFifoQueue;
    private final CallLogRepository callLogRepository;
    private final CallerRepository callerRepository;
    private final AgentRepository agentRepository;
    private final ReentrantLock assignmentLock = new ReentrantLock();

    public CallQueueService(
            CallFifoQueue callFifoQueue,
            CallLogRepository callLogRepository,
            CallerRepository callerRepository,
            AgentRepository agentRepository
    ) {
        this.callFifoQueue = callFifoQueue;
        this.callLogRepository = callLogRepository;
        this.callerRepository = callerRepository;
        this.agentRepository = agentRepository;
    }

    @Transactional
    public CallResponse enqueueIncomingCall(CallRequest request) {
        callerRepository.findById(request.callerId())
                .orElseThrow(() -> new ResourceNotFoundException("Caller not found with ID: " + request.callerId()));

        assignmentLock.lock();
        Long callId = null;
        try {
            String notes = (request.notes() == null || request.notes().isBlank()) ? null : request.notes().trim();
            callId = callLogRepository.createWaitingCall(request.callerId(), request.subject().trim(), notes);
            callFifoQueue.enqueue(callId);

            boolean shouldAutoAssign = request.autoAssign() == null || request.autoAssign();
            if (shouldAutoAssign) {
                tryAssignNextInternal(null);
            }

            return callLogRepository.findResponseById(callId)
                    .orElseThrow(() -> new ResourceNotFoundException("Call not found after creation."));
        } catch (RuntimeException ex) {
            if (callId != null) {
                callFifoQueue.remove(callId);
            }
            throw ex;
        } finally {
            assignmentLock.unlock();
        }
    }

    public QueueStatusResponse getQueueStatus() {
        List<Long> queuedIds = callFifoQueue.snapshot();
        List<QueueItemResponse> items = new ArrayList<>(queuedIds.size());
        Instant now = Instant.now();
        int position = 1;

        for (Long callId : queuedIds) {
            Optional<CallResponse> callOpt = callLogRepository.findResponseById(callId);
            if (callOpt.isPresent() && callOpt.get().status() == CallStatus.WAITING) {
                CallResponse call = callOpt.get();
                long waitSec = Math.max(0L, Duration.between(call.queuedAt(), now).getSeconds());
                items.add(new QueueItemResponse(
                        position++,
                        call.id(),
                        call.callerId(),
                        call.callerName(),
                        call.callerPhone(),
                        call.subject(),
                        call.status(),
                        call.queuedAt(),
                        waitSec
                ));
            }
        }

        long availableAgents = agentRepository.countAll(null, Availability.AVAILABLE);
        Long nextId = items.isEmpty() ? null : items.get(0).callId();
        return new QueueStatusResponse(items.size(), items.isEmpty(), nextId, availableAgents, items);
    }

    public Optional<QueueItemResponse> peekNext() {
        return callFifoQueue.peek()
                .flatMap(callLogRepository::findResponseById)
                .filter(c -> c.status() == CallStatus.WAITING)
                .map(c -> new QueueItemResponse(
                        1,
                        c.id(),
                        c.callerId(),
                        c.callerName(),
                        c.callerPhone(),
                        c.subject(),
                        c.status(),
                        c.queuedAt(),
                        Math.max(0L, Duration.between(c.queuedAt(), Instant.now()).getSeconds())
                ));
    }

    @Transactional
    public Optional<CallResponse> assignNextCall(Long preferredAgentId) {
        assignmentLock.lock();
        try {
            if (callFifoQueue.isEmpty()) {
                return Optional.empty();
            }
            if (preferredAgentId != null) {
                Agent agent = agentRepository.findById(preferredAgentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Agent not found with ID: " + preferredAgentId));
                if (agent.availability() != Availability.AVAILABLE) {
                    throw new ConflictException("Agent '" + agent.fullName() + "' is currently " + agent.availability() + " and cannot receive a call.");
                }
            }
            return tryAssignNextInternal(preferredAgentId);
        } finally {
            assignmentLock.unlock();
        }
    }

    @Transactional
    public CallResponse completeCall(Long callId, String notes) {
        assignmentLock.lock();
        try {
            CallLog call = callLogRepository.findById(callId)
                    .orElseThrow(() -> new ResourceNotFoundException("Call not found with ID: " + callId));

            if (call.status() != CallStatus.ONGOING) {
                throw new ConflictException("Only ONGOING calls can be completed. Current status: " + call.status());
            }

            Instant start = call.startedAt() != null ? call.startedAt() : call.queuedAt();
            int durationSeconds = (int) Math.max(0L, Duration.between(start, Instant.now()).getSeconds());
            String normalizedNotes = (notes == null || notes.isBlank()) ? null : notes.trim();

            callLogRepository.completeCall(callId, durationSeconds, normalizedNotes);

            if (call.agentId() != null) {
                agentRepository.updateAvailability(call.agentId(), Availability.AVAILABLE);
                tryAssignNextInternal(call.agentId());
            }

            return callLogRepository.findResponseById(callId)
                    .orElseThrow(() -> new ResourceNotFoundException("Call not found with ID: " + callId));
        } finally {
            assignmentLock.unlock();
        }
    }

    @Transactional
    public CallResponse cancelCall(Long callId, String notes) {
        assignmentLock.lock();
        try {
            CallLog call = callLogRepository.findById(callId)
                    .orElseThrow(() -> new ResourceNotFoundException("Call not found with ID: " + callId));

            if (call.status() == CallStatus.COMPLETED || call.status() == CallStatus.CANCELLED) {
                throw new ConflictException("Call is already " + call.status() + " and cannot be cancelled.");
            }

            String normalizedNotes = (notes == null || notes.isBlank()) ? null : notes.trim();
            callLogRepository.cancelCall(callId, normalizedNotes);
            callFifoQueue.remove(callId);

            if (call.status() == CallStatus.ONGOING && call.agentId() != null) {
                agentRepository.updateAvailability(call.agentId(), Availability.AVAILABLE);
                tryAssignNextInternal(call.agentId());
            }

            return callLogRepository.findResponseById(callId)
                    .orElseThrow(() -> new ResourceNotFoundException("Call not found with ID: " + callId));
        } finally {
            assignmentLock.unlock();
        }
    }

    public PageResponse<CallResponse> listCalls(String search, CallStatus status, Long callerId, Long agentId,
                                                Instant from, Instant to, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        List<CallResponse> items = callLogRepository.findAll(search, status, callerId, agentId, from, to, safePage, safeSize);
        long total = callLogRepository.countAll(search, status, callerId, agentId, from, to);
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public CallResponse getCall(Long id) {
        return callLogRepository.findResponseById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found with ID: " + id));
    }

    public List<CallResponse> listCompletedWithoutFeedback() {
        return callLogRepository.findCompletedCallsWithoutFeedback();
    }

    /**
     * Must be called while holding assignmentLock inside an active transaction.
     */
    private Optional<CallResponse> tryAssignNextInternal(Long preferredAgentId) {
        Optional<Long> nextCallIdOpt = callFifoQueue.peek();
        if (nextCallIdOpt.isEmpty()) {
            return Optional.empty();
        }

        Long targetAgentId = null;
        if (preferredAgentId != null) {
            if (agentRepository.claimAgentIfAvailable(preferredAgentId)) {
                targetAgentId = preferredAgentId;
            }
        } else {
            Optional<Agent> availableAgent = agentRepository.findFirstAvailableForUpdate();
            if (availableAgent.isPresent() && agentRepository.claimAgentIfAvailable(availableAgent.get().id())) {
                targetAgentId = availableAgent.get().id();
            }
        }

        if (targetAgentId == null) {
            return Optional.empty();
        }

        Long callId = callFifoQueue.dequeue().orElse(null);
        if (callId == null) {
            agentRepository.updateAvailability(targetAgentId, Availability.AVAILABLE);
            return Optional.empty();
        }

        int updated = callLogRepository.assignToAgent(callId, targetAgentId);
        if (updated == 0) {
            agentRepository.updateAvailability(targetAgentId, Availability.AVAILABLE);
            return tryAssignNextInternal(preferredAgentId);
        }

        return callLogRepository.findResponseById(callId);
    }
}
