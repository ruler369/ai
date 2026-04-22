package org.example.ai.platform.collaboration.service;

import org.example.ai.platform.collaboration.dto.CollaborationEvent;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CollaborationEventService {

    public CollaborationEvent presence(String action,
                                       Long projectId,
                                       Long paperId,
                                       Long userId,
                                       String username,
                                       String displayName,
                                       int activeUsers) {
        return new CollaborationEvent(
                "presence",
                action,
                projectId,
                paperId,
                userId,
                normalize(username, "user"),
                normalize(displayName, normalize(username, "user")),
                null,
                null,
                activeUsers,
                System.currentTimeMillis()
        );
    }

    public CollaborationEvent highlight(Long projectId,
                                        Long paperId,
                                        Long userId,
                                        String username,
                                        String displayName,
                                        String locator,
                                        String selectedText,
                                        int activeUsers) {
        return new CollaborationEvent(
                "highlight",
                "update",
                projectId,
                paperId,
                userId,
                normalize(username, "user"),
                normalize(displayName, normalize(username, "user")),
                normalize(locator, "selection"),
                excerpt(normalize(selectedText, "")),
                activeUsers,
                System.currentTimeMillis()
        );
    }

    private String excerpt(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        return text.length() <= 180 ? text : text.substring(0, 177) + "...";
    }

    private String normalize(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }
}
