package com.callcenter.controller;

import com.callcenter.dto.AssignCallRequest;
import com.callcenter.dto.CallRequest;
import com.callcenter.dto.CallResponse;
import com.callcenter.dto.QueueItemResponse;
import com.callcenter.dto.QueueStatusResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.service.CallQueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/queue")
public class QueueController {

    private final CallQueueService callQueueService;

    public QueueController(CallQueueService callQueueService) {
        this.callQueueService = callQueueService;
    }

    @GetMapping
    public QueueStatusResponse getQueue() {
        return callQueueService.getQueueStatus();
    }

    @GetMapping("/next")
    public ResponseEntity<?> peekNext() {
        return callQueueService.peekNext()
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(Map.of(
                        "empty", true,
                        "message", "No calls are currently waiting."
                )));
    }

    @PostMapping("/enqueue")
    public ResponseEntity<CallResponse> enqueue(@Valid @RequestBody CallRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callQueueService.enqueueIncomingCall(request));
    }

    @PostMapping("/assign-next")
    public ResponseEntity<CallResponse> assignNext(@RequestBody(required = false) AssignCallRequest request) {
        Long preferredAgentId = request != null ? request.agentId() : null;
        return callQueueService.assignNextCall(preferredAgentId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ConflictException(
                        callQueueService.getQueueStatus().empty()
                                ? "No calls are currently waiting in the queue."
                                : "No agents are currently available. Waiting calls will remain in the queue until an agent becomes available."
                ));
    }
}
