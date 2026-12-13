package com.callcenter.dto;

import com.callcenter.model.Role;
import com.callcenter.security.CustomUserDetails;

public record UserProfileDto(
        Long id,
        String username,
        String email,
        String fullName,
        Role role,
        Long agentId
) {
    public static UserProfileDto from(CustomUserDetails user) {
        return new UserProfileDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAgentId()
        );
    }
}
