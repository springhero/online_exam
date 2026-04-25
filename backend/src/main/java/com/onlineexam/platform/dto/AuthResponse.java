package com.onlineexam.platform.dto;

public record AuthResponse(
        String token,
        UserResponse user
) {
}
