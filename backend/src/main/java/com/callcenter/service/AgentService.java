package com.callcenter.service;

import com.callcenter.dto.AgentRequest;
import com.callcenter.dto.AgentResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.exception.ResourceNotFoundException;
import com.callcenter.model.Agent;
import com.callcenter.model.Availability;
import com.callcenter.repository.AgentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AgentService {

    private final AgentRepository agentRepository;

    public AgentService(AgentRepository agentRepository) {
        this.agentRepository = agentRepository;
    }

    public PageResponse<AgentResponse> listAgents(String search, Availability availability, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        List<AgentResponse> items = agentRepository.findAll(search, availability, safePage, safeSize);
        long total = agentRepository.countAll(search, availability);
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public AgentResponse getAgent(Long id) {
        return agentRepository.findResponseById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found with ID: " + id));
    }

    @Transactional
    public AgentResponse createAgent(AgentRequest request) {
        String code = request.agentCode().trim().toUpperCase();
        String email = request.email().trim().toLowerCase();
        if (agentRepository.existsByAgentCode(code, null)) {
            throw new ConflictException("Agent code '" + code + "' is already in use.");
        }
        if (agentRepository.existsByEmail(email, null)) {
            throw new ConflictException("Agent email '" + email + "' is already registered.");
        }
        Availability initialAvailability = request.availability() != null ? request.availability() : Availability.OFFLINE;
        Long id = agentRepository.create(code, request.fullName().trim(), email, request.phoneNumber().trim(), initialAvailability);
        return getAgent(id);
    }

    @Transactional
    public AgentResponse updateAgent(Long id, AgentRequest request) {
        agentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found with ID: " + id));

        String code = request.agentCode().trim().toUpperCase();
        String email = request.email().trim().toLowerCase();
        if (agentRepository.existsByAgentCode(code, id)) {
            throw new ConflictException("Another agent already uses code '" + code + "'.");
        }
        if (agentRepository.existsByEmail(email, id)) {
            throw new ConflictException("Another agent already uses email '" + email + "'.");
        }

        agentRepository.update(id, code, request.fullName().trim(), email, request.phoneNumber().trim());
        return getAgent(id);
    }

    @Transactional
    public AgentResponse updateAvailability(Long id, Availability availability) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found with ID: " + id));

        if (agent.availability() == Availability.BUSY && availability != Availability.BUSY && agentRepository.hasOngoingCall(id)) {
            throw new ConflictException("Cannot change availability while the agent has an ongoing call. Complete or cancel the call first.");
        }

        agentRepository.updateAvailability(id, availability);
        return getAgent(id);
    }

    @Transactional
    public void deleteAgent(Long id) {
        agentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found with ID: " + id));
        if (agentRepository.hasOngoingCall(id)) {
            throw new ConflictException("Cannot remove an agent who currently has an ongoing call.");
        }
        if (agentRepository.countCallsByAgentId(id) > 0) {
            throw new ConflictException("Cannot remove agent because they have historical call logs.");
        }
        agentRepository.delete(id);
    }
}
