package com.callcenter.model;

import java.time.Instant;

public record User(
        Long id,
        String username,
        String email,
        String passwordHash,
        Role role,
        String fullName,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
}
