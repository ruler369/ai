package org.example.ai.platform.project.dto;

import org.example.ai.platform.project.model.ProjectMemberEntity;

public record ProjectMemberResponse(Long userId, String username, String displayName, String role) {

    public static ProjectMemberResponse from(ProjectMemberEntity member) {
        return new ProjectMemberResponse(member.getUserId(), member.getUsername(), member.getDisplayName(), member.getMemberRole());
    }
}