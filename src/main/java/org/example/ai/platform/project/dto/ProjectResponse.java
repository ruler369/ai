package org.example.ai.platform.project.dto;

import org.example.ai.platform.paper.dto.PaperResponse;
import org.example.ai.platform.project.model.ProjectEntity;

import java.util.List;

public record ProjectResponse(Long id,
                              String projectCode,
                              String name,
                              String description,
                              List<ProjectMemberResponse> members,
                              List<PaperResponse> papers) {

    public static ProjectResponse from(ProjectEntity project,
                                       List<ProjectMemberResponse> members,
                                       List<PaperResponse> papers) {
        return new ProjectResponse(project.getId(), project.getProjectCode(), project.getName(), project.getDescription(), members, papers);
    }
}