package org.example.ai.platform.user.dto;

import org.example.ai.platform.user.model.UserEntity;

public record UserResponse(Long id, String username, String email, String displayName, String avatarPath) {

    public static UserResponse from(UserEntity user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getDisplayName(), user.getAvatarPath());
    }
}