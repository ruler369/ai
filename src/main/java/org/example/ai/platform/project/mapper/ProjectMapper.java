package org.example.ai.platform.project.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.ai.platform.project.model.ProjectEntity;

import java.util.List;

@Mapper
public interface ProjectMapper {

    @Insert("""
            INSERT INTO projects(project_code, name, description, created_by, created_at, updated_at)
            VALUES(#{projectCode}, #{name}, #{description}, #{createdBy}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(ProjectEntity project);

    @Select("""
            SELECT id,
                   project_code AS projectCode,
                   name,
                   description,
                   created_by AS createdBy,
                   created_at AS createdAt,
                   updated_at AS updatedAt
            FROM projects
            WHERE id = #{id}
            """)
    ProjectEntity findById(@Param("id") Long id);

    @Select("""
            SELECT p.id,
                   p.project_code AS projectCode,
                   p.name,
                   p.description,
                   p.created_by AS createdBy,
                   p.created_at AS createdAt,
                   p.updated_at AS updatedAt
            FROM projects p
            JOIN project_members pm ON pm.project_id = p.id
            WHERE pm.user_id = #{userId}
            ORDER BY p.updated_at DESC, p.id DESC
            """)
    List<ProjectEntity> findByUserId(@Param("userId") Long userId);

    @org.apache.ibatis.annotations.Update("""
            UPDATE projects
            SET name = #{name},
                description = #{description},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    void update(ProjectEntity project);

    @org.apache.ibatis.annotations.Delete("""
            DELETE FROM projects
            WHERE id = #{id}
            """)
    void deleteById(@Param("id") Long id);
}