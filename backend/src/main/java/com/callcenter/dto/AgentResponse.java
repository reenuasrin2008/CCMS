package com.callcenter.dto;

import com.callcenter.model.Availability;

import java.time.Instant;

public record AgentResponse(
        Long id,
        Long userId,
        String agentCode,
        String fullName,
        String email,
        String phoneNumber,
        Availability availability,
        Long activeCallId,
        String activeCallerName,
        long completedCalls,
        Double averageDurationSeconds,
        Instant createdAt,
        Instant updatedAt
) {
}
