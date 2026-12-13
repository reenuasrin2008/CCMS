package com.callcenter.model;

import java.time.Instant;

public record CallLog(
        Long id,
        Long callerId,
        Long agentId,
        String subject,
        String notes,
        CallStatus status,
        Instant queuedAt,
        Instant startedAt,
        Instant endedAt,
        Integer durationSeconds,
        Instant createdAt,
        Instant updatedAt
) {
}
