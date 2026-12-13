package com.callcenter.model;

import java.time.Instant;

public record Feedback(
        Long id,
        Long callId,
        int rating,
        String comments,
        Instant createdAt
) {
}
