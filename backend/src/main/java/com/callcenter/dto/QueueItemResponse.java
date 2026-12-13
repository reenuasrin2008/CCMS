package com.callcenter.dto;

import com.callcenter.model.CallStatus;

import java.time.Instant;

public record QueueItemResponse(
        int position,
        Long callId,
        Long callerId,
        String callerName,
        String callerPhone,
        String subject,
        CallStatus status,
        Instant queuedAt,
        long waitingSeconds
) {
}
