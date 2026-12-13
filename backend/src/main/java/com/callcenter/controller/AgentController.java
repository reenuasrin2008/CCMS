package com.callcenter.controller;

import com.callcenter.dto.AgentAvailabilityRequest;
import com.callcenter.dto.AgentRequest;
import com.callcenter.dto.AgentResponse;
import com.callcenter.dto.CallResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.model.Availability;
import com.callcenter.service.AgentService;
import com.callcenter.service.CallQueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;
    private final CallQueueService callQueueService;

    public AgentController(AgentService agentService, CallQueueService callQueueService) {
        this.agentService = agentService;
        this.callQueueService = callQueueService;
    }

    @GetMapping
    public PageResponse<AgentResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Availability availability,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return agentService.listAgents(search, availability, page, size);
    }

    @GetMapping("/{id}")
    public AgentResponse getById(@PathVariable Long id) {
        return agentService.getAgent(id);
    }

    @GetMapping("/{id}/calls")
    public PageResponse<CallResponse> getAgentCalls(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        agentService.getAgent(id);
        return callQueueService.listCalls(null, null, null, id, null, null, page, size);
    }

    @PostMapping
    public ResponseEntity<AgentResponse> create(@Valid @RequestBody AgentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agentService.createAgent(request));
    }

    @PutMapping("/{id}")
    public AgentResponse update(@PathVariable Long id, @Valid @RequestBody AgentRequest request) {
        return agentService.updateAgent(id, request);
    }

    @PatchMapping("/{id}/availability")
    public AgentResponse updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody AgentAvailabilityRequest request
    ) {
        AgentResponse updated = agentService.updateAvailability(id, request.availability());
        if (request.availability() == Availability.AVAILABLE) {
            callQueueService.assignNextCall(id);
            return agentService.getAgent(id);
        }
        return updated;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        agentService.deleteAgent(id);
        return ResponseEntity.noContent().build();
    }
}
