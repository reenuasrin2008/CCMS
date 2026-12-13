package com.callcenter.controller;

import com.callcenter.dto.CallActionRequest;
import com.callcenter.dto.CallRequest;
import com.callcenter.dto.CallResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.model.CallStatus;
import com.callcenter.service.CallQueueService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/calls")
public class CallLogController {

    private final CallQueueService callQueueService;

    public CallLogController(CallQueueService callQueueService) {
        this.callQueueService = callQueueService;
    }

    @GetMapping
    public PageResponse<CallResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CallStatus status,
            @RequestParam(required = false) Long callerId,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return callQueueService.listCalls(search, status, callerId, agentId, from, to, page, size);
    }

    @GetMapping("/{id}")
    public CallResponse getById(@PathVariable Long id) {
        return callQueueService.getCall(id);
    }

    @GetMapping("/eligible-for-feedback")
    public List<CallResponse> eligibleForFeedback() {
        return callQueueService.listCompletedWithoutFeedback();
    }

    @PostMapping
    public ResponseEntity<CallResponse> create(@Valid @RequestBody CallRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callQueueService.enqueueIncomingCall(request));
    }

    @PatchMapping("/{id}/complete")
    public CallResponse complete(@PathVariable Long id, @Valid @RequestBody(required = false) CallActionRequest request) {
        String notes = request != null ? request.notes() : null;
        return callQueueService.completeCall(id, notes);
    }

    @PatchMapping("/{id}/cancel")
    public CallResponse cancel(@PathVariable Long id, @Valid @RequestBody(required = false) CallActionRequest request) {
        String notes = request != null ? request.notes() : null;
        return callQueueService.cancelCall(id, notes);
    }
}
