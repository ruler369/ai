package org.example.ai.platform.auth.dto;

import org.example.ai.platform.user.dto.UserResponse;

public record AuthResponse(String token, UserResponse user) {
}