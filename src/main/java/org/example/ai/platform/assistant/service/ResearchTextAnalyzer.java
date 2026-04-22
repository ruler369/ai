package org.example.ai.platform.assistant.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ResearchTextAnalyzer {

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "into", "are", "was", "were", "have", "has",
            "what", "when", "where", "which", "their", "there", "about", "while", "than", "then", "also"
    );

    private ResearchTextAnalyzer() {
    }

    public static String normalizeWhitespace(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\r", "\n").replaceAll("\n{3,}", "\n\n").replaceAll("[ \t]+", " ").trim();
    }

    public static String buildSource(String... parts) {
        if (parts == null) return "";
        String joined = java.util.Arrays.stream(parts)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.joining("\n"));
        return normalizeWhitespace(joined);
    }

    public static String excerpt(String text, int maxLength) {
        String normalized = normalizeWhitespace(text);
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, Math.max(0, maxLength - 1)).trim() + "...";
    }

    public static List<String> tokenize(String text) {
        String normalized = normalizeWhitespace(text).toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return List.of();
        }
        return List.of(normalized.split("[^\\p{IsAlphabetic}\\p{IsDigit}\\u4e00-\\u9fa5]+"))
                .stream()
                .map(String::trim)
                .filter(token -> token.length() >= 2)
                .filter(token -> !STOP_WORDS.contains(token))
                .toList();
    }

    public static int score(String query, String text) {
        List<String> queryTokens = tokenize(query);
        if (queryTokens.isEmpty()) {
            return 0;
        }

        Set<String> textTokens = Set.copyOf(tokenize(text));
        int score = 0;
        String loweredText = normalizeWhitespace(text).toLowerCase(Locale.ROOT);
        String loweredQuery = normalizeWhitespace(query).toLowerCase(Locale.ROOT);

        if (!loweredQuery.isBlank() && loweredText.contains(loweredQuery)) {
            score += queryTokens.size() + 3;
        }

        for (String token : queryTokens) {
            if (textTokens.contains(token)) {
                score += 2;
            }
        }
        return score;
    }

    public static List<String> extractKeywords(String title, String category, String content, int limit) {
        String corpus = buildSource(title, category, excerpt(content, 2000));
        if (corpus.isBlank()) {
            return List.of("research");
        }

        Map<String, Long> counts = tokenize(corpus).stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<String> keywords = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry::getKey))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();

        return keywords.isEmpty() ? List.of("research") : keywords;
    }

    public static List<String> extractHighlights(String content, int limit) {
        List<Passage> passages = splitPassages(content);
        if (!passages.isEmpty()) {
            return passages.stream().map(Passage::text).limit(limit).map(text -> excerpt(text, 90)).toList();
        }

        String normalized = normalizeWhitespace(content);
        if (normalized.isBlank()) {
            return List.of();
        }

        LinkedHashSet<String> highlights = new LinkedHashSet<>();
        for (String sentence : normalized.split("(?<=[.!?。！？])")) {
            String candidate = sentence.trim();
            if (candidate.length() >= 12) {
                highlights.add(excerpt(candidate, 90));
            }
            if (highlights.size() >= limit) {
                break;
            }
        }
        return new ArrayList<>(highlights).stream().limit(limit).toList();
    }

    public static List<Passage> splitPassages(String content) {
        String normalized = normalizeWhitespace(content);
        if (normalized.isBlank()) {
            return List.of();
        }

        String[] blocks = normalized.split("\\n\\s*\\n");
        ArrayList<Passage> passages = new ArrayList<>();
        int index = 1;
        for (String block : blocks) {
            String candidate = block.replaceFirst("^[#>*\\- ]+", "").trim();
            if (candidate.length() >= 10) {
                passages.add(new Passage("paragraph " + index, candidate));
                index++;
            }
        }

        if (passages.isEmpty()) {
            passages.add(new Passage("paragraph 1", excerpt(normalized, 160)));
        }
        return passages;
    }

    public record Passage(String locator, String text) {
    }
}