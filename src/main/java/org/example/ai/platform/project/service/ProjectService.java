package org.example.ai.platform.project.service;

import org.example.ai.platform.paper.dto.PaperResponse;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.paper.model.PaperEntity;
import org.example.ai.platform.project.dto.CreateProjectRequest;
import org.example.ai.platform.project.dto.ProjectMemberResponse;
import org.example.ai.platform.project.dto.ProjectResponse;
import org.example.ai.platform.project.mapper.ProjectMapper;
import org.example.ai.platform.project.mapper.ProjectMemberMapper;
import org.example.ai.platform.project.model.ProjectEntity;
import org.example.ai.platform.project.model.ProjectMemberEntity;
import org.example.ai.platform.user.model.UserEntity;
import org.example.ai.platform.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class ProjectService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final PaperMapper paperMapper;
    private final UserService userService;

    public ProjectService(ProjectMapper projectMapper,
                          ProjectMemberMapper projectMemberMapper,
                          PaperMapper paperMapper,
                          UserService userService) {
        this.projectMapper = projectMapper;
        this.projectMemberMapper = projectMemberMapper;
        this.paperMapper = paperMapper;
        this.userService = userService;
    }

    public ProjectResponse create(Long userId, CreateProjectRequest request) {
        ProjectEntity project = new ProjectEntity();
        project.setProjectCode(UUID.randomUUID().toString().substring(0, 8));
        project.setName(request.name());
        project.setDescription(request.description());
        project.setCreatedBy(userId);
        projectMapper.insert(project);

        ProjectMemberEntity member = new ProjectMemberEntity();
        member.setProjectId(project.getId());
        member.setUserId(userId);
        member.setMemberRole("owner");
        projectMemberMapper.insert(member);

        return getProject(project.getId(), userId);
    }

    public List<ProjectResponse> listForUser(Long userId) {
        return projectMapper.findByUserId(userId).stream()
                .map(project -> toResponse(project, projectMemberMapper.findByProjectId(project.getId()), paperMapper.findByProjectId(project.getId(), null, null)))
                .toList();
    }

    public ProjectResponse getProject(Long projectId, Long userId) {
        assertMembership(projectId, userId);
        ProjectEntity project = projectMapper.findById(projectId);
        if (project == null) {
            throw new ResponseStatusException(NOT_FOUND, "Project not found");
        }
        return toResponse(project, projectMemberMapper.findByProjectId(projectId), paperMapper.findByProjectId(projectId, null, null));
    }

    public ProjectResponse inviteMember(Long projectId, Long userId, String username, String role) {
        assertMembership(projectId, userId);
        String normalizedUsername = normalizeInviteIdentifier(username);
        if (!StringUtils.hasText(normalizedUsername)) {
            throw new ResponseStatusException(BAD_REQUEST, "Invited username must not be blank");
        }

        String normalizedRole = normalizeRole(role);
        UserEntity invitedUser = userService.getByIdentifier(normalizedUsername);
        if (invitedUser == null) {
            throw new ResponseStatusException(NOT_FOUND, "Invited user not found");
        }
        if (projectMemberMapper.findByProjectIdAndUserId(projectId, invitedUser.getId()) != null) {
            throw new ResponseStatusException(CONFLICT, "User is already a project member");
        }

        ProjectMemberEntity member = new ProjectMemberEntity();
        member.setProjectId(projectId);
        member.setUserId(invitedUser.getId());
        member.setMemberRole(normalizedRole);
        projectMemberMapper.insert(member);
        return getProject(projectId, userId);
    }

    public ProjectResponse updateProject(Long projectId, Long userId, org.example.ai.platform.project.dto.UpdateProjectRequest request) {
        assertMembership(projectId, userId);
        ProjectEntity project = projectMapper.findById(projectId);
        if (project == null) {
            throw new ResponseStatusException(NOT_FOUND, "Project not found");
        }
        project.setName(request.name());
        project.setDescription(request.description());
        projectMapper.update(project);
        return getProject(projectId, userId);
    }

    public void deleteProject(Long projectId, Long userId) {
        ProjectMemberEntity member = projectMemberMapper.findByProjectIdAndUserId(projectId, userId);
        if (member == null || !"owner".equals(member.getMemberRole())) {
            throw new ResponseStatusException(FORBIDDEN, "Only the project owner can delete this project");
        }
        projectMapper.deleteById(projectId);
    }

    public void assertMembership(Long projectId, Long userId) {
        if (projectMemberMapper.findByProjectIdAndUserId(projectId, userId) == null) {
            throw new ResponseStatusException(FORBIDDEN, "No access to this project");
        }
    }

    private String normalizeInviteIdentifier(String username) {
        String trimmed = username == null ? "" : username.trim();
        return trimmed.replaceFirst("^[@＠]+", "");
    }

    private String normalizeRole(String role) {
        String normalized = role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
        if (!StringUtils.hasText(normalized)) {
            return "editor";
        }
        if (!List.of("owner", "editor", "viewer").contains(normalized)) {
            return "editor";
        }
        return normalized;
    }

    private ProjectResponse toResponse(ProjectEntity project, List<ProjectMemberEntity> members, List<PaperEntity> papers) {
        return ProjectResponse.from(
                project,
                members.stream().map(ProjectMemberResponse::from).toList(),
                papers.stream().map(PaperResponse::from).toList()
        );
    }
}
