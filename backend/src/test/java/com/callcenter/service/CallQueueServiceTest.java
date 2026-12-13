package com.callcenter.service;

import com.callcenter.dto.CallRequest;
import com.callcenter.dto.CallResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.model.Agent;
import com.callcenter.model.Availability;
import com.callcenter.model.CallLog;
import com.callcenter.model.CallStatus;
import com.callcenter.model.Caller;
import com.callcenter.queue.CallFifoQueue;
import com.callcenter.repository.AgentRepository;
import com.callcenter.repository.CallLogRepository;
import com.callcenter.repository.CallerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CallQueueServiceTest {

    @Mock
    private CallLogRepository callLogRepository;
    @Mock
    private CallerRepository callerRepository;
    @Mock
    private AgentRepository agentRepository;

    private CallFifoQueue callFifoQueue;
    private CallQueueService callQueueService;

    @BeforeEach
    void setUp() {
        callFifoQueue = new CallFifoQueue();
        callQueueService = new CallQueueService(callFifoQueue, callLogRepository, callerRepository, agentRepository);
    }

    @Test
    void enqueueAssignsImmediatelyWhenAgentIsAvailable() {
        when(callerRepository.findById(1L)).thenReturn(Optional.of(
                new Caller(1L, "Elena", "+1-555-2001", null, null, Instant.now(), Instant.now())
        ));
        when(callLogRepository.createWaitingCall(1L, "Billing help", null)).thenReturn(10L);
        Agent available = new Agent(2L, null, "AGT-101", "Maya Lin", "maya@ccms.demo", "+1-555-0101", Availability.AVAILABLE, Instant.now(), Instant.now());
        when(agentRepository.findFirstAvailableForUpdate()).thenReturn(Optional.of(available));
        when(agentRepository.claimAgentIfAvailable(2L)).thenReturn(true);
        when(callLogRepository.assignToAgent(10L, 2L)).thenReturn(1);
        when(callLogRepository.findResponseById(10L)).thenReturn(Optional.of(
                new CallResponse(10L, 1L, "Elena", "+1-555-2001", 2L, "Maya Lin", "AGT-101",
                        "Billing help", null, CallStatus.ONGOING, Instant.now(), Instant.now(), null, null, false, null, Instant.now())
        ));

        CallResponse resp = callQueueService.enqueueIncomingCall(new CallRequest(1L, "Billing help", null, true));
        assertEquals(CallStatus.ONGOING, resp.status());
        assertEquals(2L, resp.agentId());
        assertTrue(callFifoQueue.isEmpty());
    }

    @Test
    void enqueueKeepsCallWaitingWhenNoAgentAvailable() {
        when(callerRepository.findById(1L)).thenReturn(Optional.of(
                new Caller(1L, "Elena", "+1-555-2001", null, null, Instant.now(), Instant.now())
        ));
        when(callLogRepository.createWaitingCall(1L, "Support", null)).thenReturn(11L);
        when(agentRepository.findFirstAvailableForUpdate()).thenReturn(Optional.empty());
        when(callLogRepository.findResponseById(11L)).thenReturn(Optional.of(
                new CallResponse(11L, 1L, "Elena", "+1-555-2001", null, null, null,
                        "Support", null, CallStatus.WAITING, Instant.now(), null, null, null, false, null, Instant.now())
        ));

        CallResponse resp = callQueueService.enqueueIncomingCall(new CallRequest(1L, "Support", null, true));
        assertEquals(CallStatus.WAITING, resp.status());
        assertEquals(1, callFifoQueue.size());
        assertEquals(11L, callFifoQueue.peek().orElseThrow());
    }

    @Test
    void assignNextRejectsBusyAgent() {
        callFifoQueue.enqueue(15L);
        Agent busy = new Agent(2L, null, "AGT-102", "Liam", "liam@ccms.demo", "+1-555-0102", Availability.BUSY, Instant.now(), Instant.now());
        when(agentRepository.findById(2L)).thenReturn(Optional.of(busy));

        assertThrows(ConflictException.class, () -> callQueueService.assignNextCall(2L));
        assertEquals(1, callFifoQueue.size());
    }

    @Test
    void completeCallFreesAgentAndProcessesNextQueuedCall() {
        callFifoQueue.enqueue(20L);
        CallLog ongoing = new CallLog(10L, 1L, 2L, "Active", null, CallStatus.ONGOING,
                Instant.now().minusSeconds(120), Instant.now().minusSeconds(90), null, null, Instant.now(), Instant.now());
        when(callLogRepository.findById(10L)).thenReturn(Optional.of(ongoing));
        when(callLogRepository.completeCall(eq(10L), anyInt(), isNull())).thenReturn(1);
        when(agentRepository.claimAgentIfAvailable(2L)).thenReturn(true);
        when(callLogRepository.assignToAgent(20L, 2L)).thenReturn(1);
        when(callLogRepository.findResponseById(20L)).thenReturn(Optional.of(
                new CallResponse(20L, 1L, "Elena", "+1-555-2001", 2L, "Maya Lin", "AGT-101",
                        "Queued", null, CallStatus.ONGOING, Instant.now(), Instant.now(), null, null, false, null, Instant.now())
        ));
        when(callLogRepository.findResponseById(10L)).thenReturn(Optional.of(
                new CallResponse(10L, 1L, "Elena", "+1-555-2001", 2L, "Maya Lin", "AGT-101",
                        "Active", null, CallStatus.COMPLETED, Instant.now(), Instant.now(), Instant.now(), 90, false, null, Instant.now())
        ));

        CallResponse completed = callQueueService.completeCall(10L, null);
        assertEquals(CallStatus.COMPLETED, completed.status());
        assertTrue(callFifoQueue.isEmpty());
        verify(agentRepository).updateAvailability(2L, Availability.AVAILABLE);
        verify(callLogRepository).assignToAgent(20L, 2L);
    }
}
