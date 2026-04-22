package org.example.ai.platform.collaboration.dto;

public record CollaborationMessage(String type,
                                   String locator,
                                   String selectedText) {
}
