package com.callcenter.dto;

import com.callcenter.model.Availability;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AgentRequest(
        @NotBlank(message = "Agent code is required.")
        @Pattern(regexp = "^[A-Za-z0-9\\-_]{3,20}$", message = "Agent code must be 3-20 alphanumeric, hyphen, or underscore characters.")
        String agentCode,

        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
        String fullName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Please enter a valid email address.")
        @Size(max = 120, message = "Email must not exceed 120 characters.")
        String email,

        @NotBlank(message = "Phone number is required.")
        @Pattern(regexp = "^[+0-9][0-9\\-\\s()]{6,19}$", message = "Phone number must be 7-20 characters.")
        String phoneNumber,

        Availability availability
) {
}
