package com.callcenter.dto;

import com.callcenter.model.Availability;
import jakarta.validation.constraints.NotNull;

public record AgentAvailabilityRequest(
        @NotNull(message = "Availability status is required.")
        Availability availability
) {
}
