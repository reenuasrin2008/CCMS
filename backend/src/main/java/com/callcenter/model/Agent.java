package com.callcenter.model;

import java.time.Instant;

public record Agent(
        Long id,
        Long userId,
        String agentCode,
        String fullName,
        String email,
        String phoneNumber,
        Availability availability,
        Instant createdAt,
        Instant updatedAt
) {
}
