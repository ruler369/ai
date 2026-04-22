package org.example.ai.platform.project.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.ai.platform.project.model.ProjectMemberEntity;

import java.util.List;

@Mapper
public interface ProjectMemberMapper {

    @Insert("""
            INSERT INTO project_members(project_id, user_id, member_role, joined_at)
            VALUES(#{projectId}, #{userId}, #{memberRole}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(ProjectMemberEntity member);

    @Select("""
            SELECT pm.id,
                   pm.project_id AS projectId,
                   pm.user_id AS userId,
                   pm.member_role AS memberRole,
                   pm.joined_at AS joinedAt,
                   u.username AS username,
                   u.display_name AS displayName
            FROM project_members pm
            JOIN users u ON u.id = pm.user_id
            WHERE pm.project_id = #{projectId}
            ORDER BY pm.id ASC
            """)
    List<ProjectMemberEntity> findByProjectId(@Param("projectId") Long projectId);

    @Select("""
            SELECT id,
                   project_id AS projectId,
                   user_id AS userId,
                   member_role AS memberRole,
                   joined_at AS joinedAt
            FROM project_members
            WHERE project_id = #{projectId} AND user_id = #{userId}
            """)
    ProjectMemberEntity findByProjectIdAndUserId(@Param("projectId") Long projectId, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM project_members WHERE user_id = #{userId}")
    int countProjectsForUser(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM project_members WHERE project_id IN (SELECT project_id FROM project_members WHERE user_id = #{userId})")
    int countMembersAcrossUserProjects(@Param("userId") Long userId);
}