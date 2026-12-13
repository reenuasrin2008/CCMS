package com.callcenter.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CallerRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
        String fullName,

        @NotBlank(message = "Phone number is required.")
        @Pattern(regexp = "^[+0-9][0-9\\-\\s()]{6,19}$", message = "Phone number must be 7-20 characters and contain only digits, spaces, +, -, or parentheses.")
        String phoneNumber,

        @Email(message = "Please enter a valid email address.")
        @Size(max = 120, message = "Email must not exceed 120 characters.")
        String email,

        @Size(max = 500, message = "Notes must not exceed 500 characters.")
        String notes
) {
}
