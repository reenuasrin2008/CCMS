package com.callcenter.dto;

import java.time.Instant;

public record FeedbackResponse(
        Long id,
        Long callId,
        String callSubject,
        Long callerId,
        String callerName,
        Long agentId,
        String agentName,
        int rating,
        String comments,
        Instant createdAt
) {
}
