package com.callcenter.controller;

import com.callcenter.dto.CallResponse;
import com.callcenter.dto.CallerRequest;
import com.callcenter.dto.CallerResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.service.CallQueueService;
import com.callcenter.service.CallerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/callers")
public class CallerController {

    private final CallerService callerService;
    private final CallQueueService callQueueService;

    public CallerController(CallerService callerService, CallQueueService callQueueService) {
        this.callerService = callerService;
        this.callQueueService = callQueueService;
    }

    @GetMapping
    public PageResponse<CallerResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return callerService.listCallers(search, page, size, sortBy, sortDir);
    }

    @GetMapping("/{id}")
    public CallerResponse getById(@PathVariable Long id) {
        return callerService.getCaller(id);
    }

    @GetMapping("/{id}/calls")
    public PageResponse<CallResponse> getCallerCalls(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        callerService.getCaller(id);
        return callQueueService.listCalls(null, null, id, null, null, null, page, size);
    }

    @PostMapping
    public ResponseEntity<CallerResponse> create(@Valid @RequestBody CallerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(callerService.createCaller(request));
    }

    @PutMapping("/{id}")
    public CallerResponse update(@PathVariable Long id, @Valid @RequestBody CallerRequest request) {
        return callerService.updateCaller(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        callerService.deleteCaller(id);
        return ResponseEntity.noContent().build();
    }
}
