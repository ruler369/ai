package org.example.ai.platform.project.controller;

import jakarta.validation.Valid;
import org.example.ai.platform.project.dto.CreateProjectRequest;
import org.example.ai.platform.project.dto.InviteMemberRequest;
import org.example.ai.platform.project.dto.ProjectResponse;
import org.example.ai.platform.project.service.ProjectService;
import org.example.ai.platform.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final SecurityUtils securityUtils;

    public ProjectController(ProjectService projectService, SecurityUtils securityUtils) {
        this.projectService = projectService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public List<ProjectResponse> list() {
        return projectService.listForUser(securityUtils.currentUserId());
    }

    @PostMapping
    public ProjectResponse create(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.create(securityUtils.currentUserId(), request);
    }

    @GetMapping("/{projectId}")
    public ProjectResponse get(@PathVariable Long projectId) {
        return projectService.getProject(projectId, securityUtils.currentUserId());
    }

    @PostMapping("/{projectId}/members")
    public ProjectResponse invite(@PathVariable Long projectId, @Valid @RequestBody InviteMemberRequest request) {
        return projectService.inviteMember(projectId, securityUtils.currentUserId(), request.username(), request.role());
    }

    @org.springframework.web.bind.annotation.PutMapping("/{projectId}")
    public ProjectResponse updateProject(@PathVariable Long projectId, @Valid @RequestBody org.example.ai.platform.project.dto.UpdateProjectRequest request) {
        return projectService.updateProject(projectId, securityUtils.currentUserId(), request);
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{projectId}")
    public void deleteProject(@PathVariable Long projectId) {
        projectService.deleteProject(projectId, securityUtils.currentUserId());
    }
}