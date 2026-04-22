package org.example.ai.platform.comment.dto;

import org.example.ai.platform.comment.model.PaperCommentEntity;

import java.time.LocalDateTime;

public record PaperCommentResponse(Long id,
                                   AuthorSummary author,
                                   String content,
                                   LocalDateTime createdAt) {

    public static PaperCommentResponse from(PaperCommentEntity comment) {
        return new PaperCommentResponse(
                comment.getId(),
                new AuthorSummary(comment.getUserId(), comment.getUsername(), comment.getDisplayName()),
                comment.getContent(),
                comment.getCreatedAt()
        );
    }

    public record AuthorSummary(Long id, String username, String displayName) {
    }
}