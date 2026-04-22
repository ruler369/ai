package org.example.ai.platform.assistant.service;

import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import org.example.ai.platform.activity.mapper.ResearchActivityMapper;
import org.example.ai.platform.assistant.dto.PaperAssistantResponse;
import org.example.ai.platform.paper.model.PaperEntity;
import org.example.ai.platform.paper.service.PaperService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class PaperAssistantService {

    private final PaperService paperService;
    private final ResearchActivityMapper researchActivityMapper;
    private final PaperAssistantModelService paperAssistantModelService;

    public PaperAssistantService(PaperService paperService,
                                 ResearchActivityMapper researchActivityMapper,
                                 PaperAssistantModelService paperAssistantModelService) {
        this.paperService = paperService;
        this.researchActivityMapper = researchActivityMapper;
        this.paperAssistantModelService = paperAssistantModelService;
    }

    public PaperAssistantResponse runTool(Long projectId,
                                          Long paperId,
                                          Long userId,
                                          String toolName,
                                          String selectedText,
                                          String question,
                                          String formulaImageBase64,
                                          String formulaMimeType) {
        String tool = toolName == null ? "summary" : toolName.trim().toLowerCase(Locale.ROOT);
        if (!List.of("summary", "explain", "translate", "polish", "keywords", "qa", "latex").contains(tool)) {
            throw new ResponseStatusException(BAD_REQUEST, "Unsupported assistant tool");
        }

        PaperEntity paper = paperService.requirePaper(projectId, paperId, userId);
        String fullSource = ResearchTextAnalyzer.buildSource(
                paper.getContentText(),
                paper.getAbstractText(),
                paper.getTitle(),
                paper.getCategory(),
                paper.getAuthorsText()
        );
        String sourceText = tool.equals("latex")
                ? ResearchTextAnalyzer.normalizeWhitespace(firstNonBlank(selectedText, question))
                : StringUtils.hasText(selectedText)
                    ? ResearchTextAnalyzer.normalizeWhitespace(selectedText)
                    : fullSource;

        List<String> keywords = ResearchTextAnalyzer.extractKeywords(paper.getTitle(), paper.getCategory(), sourceText, 5);
        List<ResearchTextAnalyzer.Passage> passages = ResearchTextAnalyzer.splitPassages(sourceText);
        List<PaperAssistantResponse.Citation> defaultCitations = buildCitations(passages);
        List<String> highlights = passages.stream()
                .map(ResearchTextAnalyzer.Passage::text)
                .limit(3)
                .map(text -> ResearchTextAnalyzer.excerpt(text, 90))
                .toList();

        String effectiveQuestion = tool.equals("qa")
                ? normalizeQaQuestion(question, selectedText, paper.getTitle())
                : question;

        String activityText = tool.equals("qa") ? effectiveQuestion : sourceText;
        researchActivityMapper.insertQuestionEvent(projectId, paperId, userId, tool, ResearchTextAnalyzer.excerpt(activityText, 240));

        String content = switch (tool) {
            case "summary" -> buildSummaryWithModel(paper, sourceText, keywords);
            case "explain" -> buildExplanationWithModel(paper, sourceText, keywords);
            case "translate" -> buildTranslationWithModel(paper, sourceText, keywords);
            case "polish" -> buildPolishWithModel(paper, sourceText, keywords);
            case "keywords" -> buildKeywordOverviewWithModel(paper, sourceText, keywords);
            case "qa" -> buildQaAnswerWithModel(effectiveQuestion, fullSource, paper.getTitle());
            case "latex" -> buildLatexAnswerWithModel(selectedText, question, formulaImageBase64, formulaMimeType);
            default -> throw new ResponseStatusException(BAD_REQUEST, "Unsupported assistant tool");
        };

        String qaEvidenceQuery = normalizeQaEvidenceQuery(effectiveQuestion, paper.getTitle());
        List<PaperAssistantResponse.Citation> responseCitations;
        if (tool.equals("qa")) {
            responseCitations = buildCitations(findRelevantPassages(qaEvidenceQuery, fullSource));
        } else if (tool.equals("latex")) {
            responseCitations = List.of();
        } else {
            responseCitations = defaultCitations;
        }

        return new PaperAssistantResponse(tool, content, keywords, highlights, responseCitations);
    }

    private List<ResearchTextAnalyzer.Passage> findRelevantPassages(String question, String sourceText) {
        List<ResearchTextAnalyzer.Passage> passages = ResearchTextAnalyzer.splitPassages(sourceText);
        List<ResearchTextAnalyzer.Passage> ranked = passages.stream()
                .filter(passage -> ResearchTextAnalyzer.score(question, passage.text()) > 0)
                .sorted((left, right) -> Integer.compare(
                        ResearchTextAnalyzer.score(question, right.text()),
                        ResearchTextAnalyzer.score(question, left.text())
                ))
                .limit(2)
                .toList();
        return ranked.isEmpty() ? passages.stream().limit(2).toList() : ranked;
    }

    private List<PaperAssistantResponse.Citation> buildCitations(List<ResearchTextAnalyzer.Passage> passages) {
        List<ResearchTextAnalyzer.Passage> effective = passages.isEmpty()
                ? List.of(new ResearchTextAnalyzer.Passage("paragraph 1", "No parsed content available."))
                : passages;
        return effective.stream()
                .limit(2)
                .map(passage -> new PaperAssistantResponse.Citation(1, passage.locator(), ResearchTextAnalyzer.excerpt(passage.text(), 140)))
                .toList();
    }

    private String buildSummary(PaperEntity paper, String sourceText, List<String> keywords) {
        return "Paper '" + paper.getTitle() + "' mainly discusses "
                + String.join(", ", keywords.subList(0, Math.min(3, keywords.size())))
                + ". Based on the parsed text, the main theme is " + ResearchTextAnalyzer.excerpt(sourceText, 140)
                + ". The next useful follow-up is to ask about method design, evaluation setup, and trade-offs against related work.";
    }

    private String buildExplanation(String sourceText, List<String> keywords) {
        return "This passage is mainly about "
                + String.join(", ", keywords.subList(0, Math.min(3, keywords.size())))
                + ". In plain terms, it says " + ResearchTextAnalyzer.excerpt(sourceText, 160) + ".";
    }

    private String buildTranslation(String sourceText, List<String> keywords) {
        return "Academic English draft: This passage focuses on "
                + String.join(", ", keywords.subList(0, Math.min(3, keywords.size())))
                + ". It states that " + ResearchTextAnalyzer.excerpt(sourceText, 160) + ".";
    }

    private String buildPolish(String sourceText, List<String> keywords) {
        return "Polished academic version: This section develops the discussion around "
                + String.join(", ", keywords.subList(0, Math.min(3, keywords.size())))
                + ", emphasizing that " + ResearchTextAnalyzer.excerpt(sourceText, 160) + ".";
    }

    private String buildKeywordOverview(List<String> keywords, String title) {
        return "High-frequency themes in '" + title + "' include: " + String.join(", ", keywords)
                + ". These terms can be reused as seeds for library search and knowledge mapping.";
    }

    private String buildQaAnswer(String question, String fullSource, String title) {
        List<ResearchTextAnalyzer.Passage> relevant = findRelevantPassages(normalizeQaEvidenceQuery(question, title), fullSource);
        String evidence = relevant.stream()
                .map(ResearchTextAnalyzer.Passage::text)
                .map(text -> ResearchTextAnalyzer.excerpt(text, 120))
                .reduce((left, right) -> left + " " + right)
                .orElse("No parsed evidence available.");
        return "According to '" + title + "', the answer to '" + question + "' is: " + evidence;
    }

    private String normalizeQaQuestion(String question, String selectedText, String title) {
        String normalized = ResearchTextAnalyzer.normalizeWhitespace(firstNonBlank(question, selectedText));
        if (StringUtils.hasText(normalized)) {
            return normalized;
        }
        return "What are the core contributions, method, and limitations of '" + title + "'?";
    }

    private String buildSummaryWithModel(PaperEntity paper, String sourceText, List<String> keywords) {
        return paperAssistantModelService.complete(
                        """
                        You are a research paper assistant.
                        Write a concise Chinese summary in markdown with:
                        1. one sentence on the main topic,
                        2. one sentence on the method or focus,
                        3. one sentence on the most useful follow-up question.
                        Stay grounded in the supplied paper context.
                        """,
                        List.of(TextContent.from(buildPaperContextPrompt(
                                paper,
                                sourceText,
                                "Summarize the current paper for a student research team.",
                                keywords
                        ))))
                .orElseGet(() -> buildSummary(paper, sourceText, keywords));
    }

    private String buildExplanationWithModel(PaperEntity paper, String sourceText, List<String> keywords) {
        return paperAssistantModelService.complete(
                        """
                        You are a research paper assistant.
                        Explain the passage in clear Chinese. Keep technical terms accurate, simplify jargon,
                        and end with one short sentence about why the passage matters.
                        Return markdown.
                        """,
                        List.of(TextContent.from(buildPaperContextPrompt(
                                paper,
                                sourceText,
                                "Explain the selected passage.",
                                keywords
                        ))))
                .orElseGet(() -> buildExplanation(sourceText, keywords));
    }

    private String buildTranslationWithModel(PaperEntity paper, String sourceText, List<String> keywords) {
        return paperAssistantModelService.complete(
                        """
                        You are a research paper assistant.
                        Translate the passage into polished academic English.
                        Preserve technical terminology and meaning. Return markdown only.
                        """,
                        List.of(TextContent.from(buildPaperContextPrompt(
                                paper,
                                sourceText,
                                "Translate the selected passage into academic English.",
                                keywords
                        ))))
                .orElseGet(() -> buildTranslation(sourceText, keywords));
    }

    private String buildPolishWithModel(PaperEntity paper, String sourceText, List<String> keywords) {
        return paperAssistantModelService.complete(
                        """
                        You are a research writing assistant.
                        Polish the passage into a tighter academic style while preserving meaning.
                        Keep the original language if it is already English; otherwise polish it into formal Chinese.
                        Return markdown only.
                        """,
                        List.of(TextContent.from(buildPaperContextPrompt(
                                paper,
                                sourceText,
                                "Polish the selected passage.",
                                keywords
                        ))))
                .orElseGet(() -> buildPolish(sourceText, keywords));
    }

    private String buildKeywordOverviewWithModel(PaperEntity paper, String sourceText, List<String> keywords) {
        return paperAssistantModelService.complete(
                        """
                        You are a research paper assistant.
                        Return a short markdown list of the most important themes or keywords in the paper
                        and one sentence on how the team can reuse them for future search.
                        """,
                        List.of(TextContent.from(buildPaperContextPrompt(
                                paper,
                                sourceText,
                                "List the most important paper keywords.",
                                keywords
                        ))))
                .orElseGet(() -> buildKeywordOverview(keywords, paper.getTitle()));
    }

    private String buildQaAnswerWithModel(String question, String fullSource, String title) {
        return paperAssistantModelService.complete(
                        """
                        You are a research paper assistant.
                        Answer the user's question using only the supplied paper context.
                        If the evidence is insufficient, say so briefly.
                        Return a concise markdown answer in Chinese.
                        """,
                        List.of(TextContent.from(
                                "Paper title: " + title + "\n\n"
                                        + "Paper context:\n" + ResearchTextAnalyzer.excerpt(fullSource, 5000) + "\n\n"
                                        + "User question: " + question
                        )))
                .orElseGet(() -> buildQaAnswer(question, fullSource, title));
    }

    private String buildLatexAnswerWithModel(String selectedText,
                                             String question,
                                             String formulaImageBase64,
                                             String formulaMimeType) {
        String fallback = buildLatexAnswer(selectedText, question, formulaImageBase64, formulaMimeType);
        List<Content> contents = new ArrayList<>();
        contents.add(TextContent.from(buildLatexPrompt(selectedText, question, formulaImageBase64)));
        if (StringUtils.hasText(formulaImageBase64) && StringUtils.hasText(formulaMimeType)) {
            contents.add(ImageContent.from(formulaImageBase64, formulaMimeType));
        }

        return paperAssistantModelService.complete(
                        """
                        You are a LaTeX formula assistant.
                        Convert the supplied formula image or hint into LaTeX.
                        Return markdown with:
                        LaTeX draft:
                        ```latex
                        ...
                        ```
                        Add at most one short review note below the code block.
                        """,
                        contents
                )
                .orElse(fallback);
    }

    private String buildPaperContextPrompt(PaperEntity paper, String sourceText, String task, List<String> keywords) {
        return "Paper title: " + paper.getTitle() + "\n"
                + "Category: " + firstNonBlank(paper.getCategory(), "uncategorized") + "\n"
                + "Authors: " + firstNonBlank(paper.getAuthorsText(), "unknown") + "\n"
                + "Reference keywords: " + String.join(", ", keywords) + "\n\n"
                + "Task: " + task + "\n\n"
                + "Paper context:\n" + ResearchTextAnalyzer.excerpt(sourceText, 5000);
    }

    private String buildLatexPrompt(String selectedText, String question, String formulaImageBase64) {
        String hint = firstNonBlank(selectedText, question);
        StringBuilder prompt = new StringBuilder("Convert the formula into valid LaTeX.");
        if (StringUtils.hasText(hint)) {
            prompt.append("\nFormula hint: ").append(hint);
        }
        if (StringUtils.hasText(formulaImageBase64)) {
            prompt.append("\nAn image is attached. Prefer the image over the hint when they differ.");
        }
        return prompt.toString();
    }

    private String normalizeQaEvidenceQuery(String question, String title) {
        List<String> titleTokens = ResearchTextAnalyzer.tokenize(title);
        List<String> filtered = ResearchTextAnalyzer.tokenize(question).stream()
                .filter(token -> !titleTokens.contains(token))
                .toList();
        return filtered.isEmpty() ? question : String.join(" ", filtered);
    }

    private String buildLatexAnswer(String selectedText,
                                    String question,
                                    String formulaImageBase64,
                                    String formulaMimeType) {
        if (!StringUtils.hasText(selectedText) && !StringUtils.hasText(question) && !StringUtils.hasText(formulaImageBase64)) {
            throw new ResponseStatusException(BAD_REQUEST, "Formula image or formula hint must not be blank for latex tool");
        }

        String hint = ResearchTextAnalyzer.normalizeWhitespace(firstNonBlank(selectedText, question));
        String latex = inferLatexExpression(hint, StringUtils.hasText(formulaImageBase64));
        StringBuilder content = new StringBuilder()
                .append("LaTeX draft:\n```latex\n")
                .append(latex)
                .append("\n```");

        if (StringUtils.hasText(hint)) {
            content.append("\n\nRecognized hint: ").append(hint);
        } else if (StringUtils.hasText(formulaMimeType)) {
            content.append("\n\nImage source detected: ").append(formulaMimeType);
        }

        content.append("\n\nReview subscripts, superscripts, and fraction grouping before using it in a paper.");
        return content.toString();
    }

    private String inferLatexExpression(String hint, boolean hasImagePayload) {
        if (!StringUtils.hasText(hint)) {
            return hasImagePayload
                    ? "\\text{Formula detected from image; add a short hint for higher accuracy.}"
                    : "\\text{No formula hint provided.}";
        }

        String normalized = hint.trim();
        String fractionCandidate = toSimpleFraction(normalized);
        if (fractionCandidate != null) {
            return fractionCandidate;
        }

        String transformed = normalized
                .replace("≤", "\\leq ")
                .replace("≥", "\\geq ")
                .replace("≠", "\\neq ")
                .replace("×", " \\times ")
                .replace("·", " \\cdot ")
                .replace("α", "\\alpha ")
                .replace("β", "\\beta ")
                .replace("γ", "\\gamma ")
                .replace("λ", "\\lambda ")
                .replace("μ", "\\mu ")
                .replace("σ", "\\sigma ")
                .replace("Σ", "\\sum ")
                .replace("π", "\\pi ");

        transformed = transformed.replaceAll("sqrt\\(([^)]+)\\)", "\\\\sqrt{$1}");
        transformed = transformed.replaceAll("([A-Za-z0-9]+)\\^([A-Za-z0-9]+)", "$1^{$2}");
        transformed = transformed.replaceAll("([A-Za-z])_(\\d+)", "$1_{$2}");
        transformed = transformed.replaceAll("\\s+", " ").trim();

        if (transformed.contains("/")) {
            String nestedFraction = toSimpleFraction(transformed);
            if (nestedFraction != null) {
                return nestedFraction;
            }
        }

        if (transformed.toLowerCase(Locale.ROOT).startsWith("sum ")) {
            return "\\sum " + transformed.substring(4).trim();
        }

        return transformed;
    }

    private String toSimpleFraction(String hint) {
        Pattern pattern = Pattern.compile("^(.+?)\\s*/\\s*(.+)$");
        Matcher matcher = pattern.matcher(hint);
        if (!matcher.matches()) {
            return null;
        }

        String numerator = matcher.group(1).trim();
        String denominator = matcher.group(2).trim();
        if (!StringUtils.hasText(numerator) || !StringUtils.hasText(denominator)) {
            return null;
        }
        return "\\frac{" + numerator + "}{" + denominator + "}";
    }

    private String firstNonBlank(String... values) {
        List<String> candidates = new ArrayList<>();
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                candidates.add(value);
            }
        }
        return candidates.isEmpty() ? "" : candidates.get(0);
    }
}
