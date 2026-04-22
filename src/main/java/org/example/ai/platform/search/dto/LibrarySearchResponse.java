package org.example.ai.platform.search.dto;

import java.util.List;

public record LibrarySearchResponse(String query, List<ResultItem> results) {

    public record ResultItem(Long projectId,
                             String projectName,
                             Long paperId,
                             String paperTitle,
                             int score,
                             String snippet,
                             List<Citation> citations) {
    }

    public record Citation(int page, String locator, String quote) {
    }
}