package com.callcenter.dto;

import com.callcenter.model.CallStatus;

import java.time.Instant;

public record CallResponse(
        Long id,
        Long callerId,
        String callerName,
        String callerPhone,
        Long agentId,
        String agentName,
        String agentCode,
        String subject,
        String notes,
        CallStatus status,
        Instant queuedAt,
        Instant startedAt,
        Instant endedAt,
        Integer durationSeconds,
        boolean hasFeedback,
        Integer feedbackRating,
        Instant createdAt
) {
}
