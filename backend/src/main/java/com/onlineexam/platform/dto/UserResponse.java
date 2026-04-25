package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.Role;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role
) {
}
