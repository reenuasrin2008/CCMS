package com.callcenter.dto;

public record DashboardSummaryDto(
        long totalCallers,
        long totalAgents,
        long availableAgents,
        long busyAgents,
        long offlineAgents,
        long activeCalls,
        long waitingCalls,
        long completedCalls,
        long cancelledCalls,
        double averageCallDurationSeconds,
        double averageSatisfactionRating,
        long totalFeedbackCount
) {
}
