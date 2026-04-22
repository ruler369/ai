package org.example.ai.platform.search.dto;

import jakarta.validation.constraints.NotBlank;

public record LibrarySearchRequest(@NotBlank String query) {
}