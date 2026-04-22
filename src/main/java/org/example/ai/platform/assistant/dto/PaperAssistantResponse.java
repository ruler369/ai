package org.example.ai.platform.assistant.dto;

import java.util.List;

public record PaperAssistantResponse(String tool,
                                     String content,
                                     List<String> keywords,
                                     List<String> highlights,
                                     List<Citation> citations) {

    public record Citation(int page, String locator, String quote) {
    }
}