package org.example.ai.platform.project.dto;

import jakarta.validation.constraints.NotBlank;

public record InviteMemberRequest(@NotBlank String username, @NotBlank String role) {
}