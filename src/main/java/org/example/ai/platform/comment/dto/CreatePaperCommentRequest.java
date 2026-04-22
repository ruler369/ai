package org.example.ai.platform.comment.dto;

import jakarta.validation.constraints.NotBlank;

public record CreatePaperCommentRequest(@NotBlank String content) {
}