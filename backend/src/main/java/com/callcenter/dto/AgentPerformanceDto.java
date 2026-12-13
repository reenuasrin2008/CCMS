package com.callcenter.dto;

import com.callcenter.model.Availability;

public record AgentPerformanceDto(
        Long agentId,
        String agentCode,
        String fullName,
        Availability availability,
        long completedCalls,
        double averageDurationSeconds,
        double averageRating
) {
}
