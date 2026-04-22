package org.example.ai.platform.collaboration.dto;

public record CollaborationEvent(String type,
                                 String action,
                                 Long projectId,
                                 Long paperId,
                                 Long userId,
                                 String username,
                                 String displayName,
                                 String locator,
                                 String selectedText,
                                 int activeUsers,
                                 long timestamp) {
}
