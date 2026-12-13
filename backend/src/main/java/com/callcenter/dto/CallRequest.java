package com.callcenter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CallRequest(
        @NotNull(message = "Caller ID is required.")
        Long callerId,

        @NotBlank(message = "Call subject is required.")
        @Size(min = 3, max = 150, message = "Subject must be between 3 and 150 characters.")
        String subject,

        @Size(max = 2000, message = "Notes must not exceed 2000 characters.")
        String notes,

        Boolean autoAssign
) {
}
