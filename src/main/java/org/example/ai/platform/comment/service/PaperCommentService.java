package org.example.ai.platform.comment.service;

import org.example.ai.platform.comment.dto.PaperCommentResponse;
import org.example.ai.platform.comment.mapper.PaperCommentMapper;
import org.example.ai.platform.comment.model.PaperCommentEntity;
import org.example.ai.platform.assistant.dto.PaperAssistantResponse;
import org.example.ai.platform.assistant.service.PaperAssistantService;
import org.example.ai.platform.paper.service.PaperService;
import org.example.ai.platform.user.model.UserEntity;
import org.example.ai.platform.user.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class PaperCommentService {

    private static final String AI_USERNAME = "ai-assistant";
    private static final String AI_EMAIL = "ai-assistant@system.local";
    private static final String AI_DISPLAY_NAME = "AI Assistant";

    private final PaperCommentMapper paperCommentMapper;
    private final PaperService paperService;
    private final PaperAssistantService paperAssistantService;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public PaperCommentService(PaperCommentMapper paperCommentMapper,
                               PaperService paperService,
                               PaperAssistantService paperAssistantService,
                               UserService userService,
                               PasswordEncoder passwordEncoder) {
        this.paperCommentMapper = paperCommentMapper;
        this.paperService = paperService;
        this.paperAssistantService = paperAssistantService;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    public List<PaperCommentResponse> list(Long projectId, Long paperId, Long userId) {
        paperService.requirePaper(projectId, paperId, userId);
        return paperCommentMapper.findByPaperId(paperId).stream().map(PaperCommentResponse::from).toList();
    }

    public PaperCommentResponse create(Long projectId, Long paperId, Long userId, String content) {
        paperService.requirePaper(projectId, paperId, userId);
        String normalizedContent = content.trim();

        PaperCommentEntity comment = new PaperCommentEntity();
        comment.setProjectId(projectId);
        comment.setPaperId(paperId);
        comment.setUserId(userId);
        comment.setContent(normalizedContent);
        paperCommentMapper.insert(comment);

        if (shouldTriggerAiComment(normalizedContent)) {
            createAiReply(projectId, paperId, userId, normalizedContent);
        }

        return PaperCommentResponse.from(paperCommentMapper.findById(comment.getId()));
    }

    private void createAiReply(Long projectId, Long paperId, Long requesterUserId, String content) {
        UserEntity aiUser = ensureAiUser();
        String prompt = stripAiMention(content);

        PaperAssistantResponse response = StringUtils.hasText(prompt)
                ? paperAssistantService.runTool(projectId, paperId, requesterUserId, "qa", null, prompt, null, null)
                : paperAssistantService.runTool(projectId, paperId, requesterUserId, "summary", null, null, null, null);

        PaperCommentEntity aiComment = new PaperCommentEntity();
        aiComment.setProjectId(projectId);
        aiComment.setPaperId(paperId);
        aiComment.setUserId(aiUser.getId());
        aiComment.setContent(buildAiCommentContent(response));
        paperCommentMapper.insert(aiComment);
    }

    private UserEntity ensureAiUser() {
        UserEntity existing = userService.getByUsername(AI_USERNAME);
        if (existing != null) {
            return existing;
        }

        UserEntity aiUser = new UserEntity();
        aiUser.setUsername(AI_USERNAME);
        aiUser.setEmail(AI_EMAIL);
        aiUser.setDisplayName(AI_DISPLAY_NAME);
        aiUser.setPasswordHash(passwordEncoder.encode("ai-assistant"));
        aiUser.setStatus("active");
        return userService.save(aiUser);
    }

    private boolean shouldTriggerAiComment(String content) {
        return content != null && content.matches("(?is).*(^|\\s)@AI\\b.*");
    }

    private String stripAiMention(String content) {
        return content == null ? "" : content.replaceFirst("(?i)(^|\\s)@AI\\b", " ").trim();
    }

    private String buildAiCommentContent(PaperAssistantResponse response) {
        StringBuilder builder = new StringBuilder(response.content());
        if (response.citations() != null && !response.citations().isEmpty()) {
            PaperAssistantResponse.Citation citation = response.citations().get(0);
            builder.append("\n\nSource: p.")
                    .append(citation.page())
                    .append(" ")
                    .append(citation.locator())
                    .append(" - ")
                    .append(citation.quote());
        }
        return builder.toString();
    }
}
