package org.example.ai.platform.assistant.dto;

public record PaperAssistantRequest(String selectedText,
                                    String question,
                                    String formulaImageBase64,
                                    String formulaMimeType) {
}
