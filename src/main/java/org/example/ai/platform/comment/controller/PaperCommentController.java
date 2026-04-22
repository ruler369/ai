package org.example.ai.platform.comment.controller;

import jakarta.validation.Valid;
import org.example.ai.platform.comment.dto.CreatePaperCommentRequest;
import org.example.ai.platform.comment.dto.PaperCommentResponse;
import org.example.ai.platform.comment.service.PaperCommentService;
import org.example.ai.platform.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/papers/{paperId}/comments")
public class PaperCommentController {

    private final PaperCommentService paperCommentService;
    private final SecurityUtils securityUtils;

    public PaperCommentController(PaperCommentService paperCommentService, SecurityUtils securityUtils) {
        this.paperCommentService = paperCommentService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public List<PaperCommentResponse> list(@PathVariable Long projectId, @PathVariable Long paperId) {
        return paperCommentService.list(projectId, paperId, securityUtils.currentUserId());
    }

    @PostMapping
    public PaperCommentResponse create(@PathVariable Long projectId,
                                       @PathVariable Long paperId,
                                       @Valid @RequestBody CreatePaperCommentRequest request) {
        return paperCommentService.create(projectId, paperId, securityUtils.currentUserId(), request.content());
    }
}