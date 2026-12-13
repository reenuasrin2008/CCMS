package com.callcenter.dto;

import jakarta.validation.constraints.Size;

public record CallActionRequest(
        @Size(max = 2000, message = "Notes must not exceed 2000 characters.")
        String notes
) {
}
