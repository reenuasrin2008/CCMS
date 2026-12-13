package com.callcenter.dto;

import com.callcenter.model.Caller;

import java.time.Instant;

public record CallerResponse(
        Long id,
        String fullName,
        String phoneNumber,
        String email,
        String notes,
        long totalCalls,
        Instant createdAt,
        Instant updatedAt
) {
    public static CallerResponse from(Caller caller, long totalCalls) {
        return new CallerResponse(
                caller.id(),
                caller.fullName(),
                caller.phoneNumber(),
                caller.email(),
                caller.notes(),
                totalCalls,
                caller.createdAt(),
                caller.updatedAt()
        );
    }
}
