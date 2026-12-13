package com.callcenter.model;

import java.time.Instant;

public record Caller(
        Long id,
        String fullName,
        String phoneNumber,
        String email,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
}
