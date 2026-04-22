package org.example.ai.platform.paper.dto;

import org.example.ai.platform.paper.model.PaperEntity;

public record PaperResponse(Long id,
                            Long projectId,
                            String title,
                            String category,
                            String authorsText,
                            String mediaType,
                            Long fileSize,
                            String originalFilename,
                            String contentText) {

    public static PaperResponse from(PaperEntity paper) {
        return new PaperResponse(
                paper.getId(),
                paper.getProjectId(),
                paper.getTitle(),
                paper.getCategory(),
                paper.getAuthorsText(),
                paper.getMediaType(),
                paper.getFileSize(),
                paper.getOriginalFilename(),
                paper.getContentText()
        );
    }
}