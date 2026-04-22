package org.example.ai.platform.activity.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.ai.platform.activity.model.ActivityDateCount;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ResearchActivityMapper {

    @Insert("""
            INSERT INTO paper_view_events(project_id, paper_id, user_id, created_at)
            VALUES(#{projectId}, #{paperId}, #{userId}, CURRENT_TIMESTAMP)
            """)
    void insertPaperView(@Param("projectId") Long projectId,
                         @Param("paperId") Long paperId,
                         @Param("userId") Long userId);

    @Insert("""
            INSERT INTO question_events(project_id, paper_id, user_id, tool_name, question_text, created_at)
            VALUES(#{projectId}, #{paperId}, #{userId}, #{toolName}, #{questionText}, CURRENT_TIMESTAMP)
            """)
    void insertQuestionEvent(@Param("projectId") Long projectId,
                             @Param("paperId") Long paperId,
                             @Param("userId") Long userId,
                             @Param("toolName") String toolName,
                             @Param("questionText") String questionText);

    @Select("""
            SELECT COUNT(*)
            FROM question_events q
            JOIN project_members pm ON pm.project_id = q.project_id
            WHERE pm.user_id = #{userId}
            """)
    int countQuestionsForUser(@Param("userId") Long userId);

    @Select("""
            SELECT CAST(v.created_at AS DATE) AS activityDate,
                   COUNT(*) AS totalCount
            FROM paper_view_events v
            JOIN project_members pm ON pm.project_id = v.project_id
            WHERE pm.user_id = #{userId}
              AND v.created_at >= #{since}
            GROUP BY CAST(v.created_at AS DATE)
            ORDER BY activityDate ASC
            """)
    List<ActivityDateCount> findViewCounts(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Select("""
            SELECT CAST(c.created_at AS DATE) AS activityDate,
                   COUNT(*) AS totalCount
            FROM paper_comments c
            JOIN project_members pm ON pm.project_id = c.project_id
            WHERE pm.user_id = #{userId}
              AND c.created_at >= #{since}
            GROUP BY CAST(c.created_at AS DATE)
            ORDER BY activityDate ASC
            """)
    List<ActivityDateCount> findCommentCounts(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Select("""
            SELECT CAST(q.created_at AS DATE) AS activityDate,
                   COUNT(*) AS totalCount
            FROM question_events q
            JOIN project_members pm ON pm.project_id = q.project_id
            WHERE pm.user_id = #{userId}
              AND q.created_at >= #{since}
            GROUP BY CAST(q.created_at AS DATE)
            ORDER BY activityDate ASC
            """)
    List<ActivityDateCount> findQuestionCounts(@Param("userId") Long userId, @Param("since") LocalDateTime since);
}