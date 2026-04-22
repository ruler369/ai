package org.example.ai.platform.assistant.controller;

import org.example.ai.platform.assistant.dto.PaperAssistantRequest;
import org.example.ai.platform.assistant.dto.PaperAssistantResponse;
import org.example.ai.platform.assistant.service.PaperAssistantService;
import org.example.ai.platform.security.SecurityUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/papers/{paperId}/assistant")
public class PaperAssistantController {

    private final PaperAssistantService paperAssistantService;
    private final SecurityUtils securityUtils;

    public PaperAssistantController(PaperAssistantService paperAssistantService, SecurityUtils securityUtils) {
        this.paperAssistantService = paperAssistantService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/{tool}")
    public PaperAssistantResponse runTool(@PathVariable Long projectId,
                                          @PathVariable Long paperId,
                                          @PathVariable String tool,
                                          @RequestBody(required = false) PaperAssistantRequest request) {
        return paperAssistantService.runTool(
                projectId,
                paperId,
                securityUtils.currentUserId(),
                tool,
                request == null ? null : request.selectedText(),
                request == null ? null : request.question(),
                request == null ? null : request.formulaImageBase64(),
                request == null ? null : request.formulaMimeType()
        );
    }
}
