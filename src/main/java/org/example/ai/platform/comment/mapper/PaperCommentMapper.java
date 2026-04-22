package org.example.ai.platform.comment.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.ai.platform.comment.model.PaperCommentEntity;

import java.util.List;

@Mapper
public interface PaperCommentMapper {

    @Insert("""
            INSERT INTO paper_comments(project_id, paper_id, user_id, content, created_at)
            VALUES(#{projectId}, #{paperId}, #{userId}, #{content}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(PaperCommentEntity comment);

    @Select("""
            SELECT c.id,
                   c.project_id AS projectId,
                   c.paper_id AS paperId,
                   c.user_id AS userId,
                   c.content,
                   c.created_at AS createdAt,
                   u.username AS username,
                   u.display_name AS displayName
            FROM paper_comments c
            JOIN users u ON u.id = c.user_id
            WHERE c.id = #{id}
            """)
    PaperCommentEntity findById(@Param("id") Long id);

    @Select("""
            SELECT c.id,
                   c.project_id AS projectId,
                   c.paper_id AS paperId,
                   c.user_id AS userId,
                   c.content,
                   c.created_at AS createdAt,
                   u.username AS username,
                   u.display_name AS displayName
            FROM paper_comments c
            JOIN users u ON u.id = c.user_id
            WHERE c.paper_id = #{paperId}
            ORDER BY c.created_at ASC, c.id ASC
            """)
    List<PaperCommentEntity> findByPaperId(@Param("paperId") Long paperId);

    @Select("""
            SELECT COUNT(*)
            FROM paper_comments c
            JOIN project_members pm ON pm.project_id = c.project_id
            WHERE pm.user_id = #{userId}
            """)
    int countForUser(@Param("userId") Long userId);
}