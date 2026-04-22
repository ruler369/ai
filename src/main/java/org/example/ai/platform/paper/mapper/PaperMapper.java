package org.example.ai.platform.paper.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.example.ai.platform.paper.model.PaperEntity;

import java.util.List;

@Mapper
public interface PaperMapper {

    @Insert("""
            INSERT INTO papers(project_id, title, category, authors_text, abstract_text, source_url, doi, publication_year,
                               original_filename, storage_path, media_type, file_size, content_text, uploaded_by,
                               created_at, updated_at)
            VALUES(#{projectId}, #{title}, #{category}, #{authorsText}, #{abstractText}, #{sourceUrl}, #{doi}, #{publicationYear},
                   #{originalFilename}, #{storagePath}, #{mediaType}, #{fileSize}, #{contentText}, #{uploadedBy},
                   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(PaperEntity paper);

    @Select("""
            SELECT id,
                   project_id AS projectId,
                   title,
                   category,
                   authors_text AS authorsText,
                   abstract_text AS abstractText,
                   source_url AS sourceUrl,
                   doi,
                   publication_year AS publicationYear,
                   original_filename AS originalFilename,
                   storage_path AS storagePath,
                   media_type AS mediaType,
                   file_size AS fileSize,
                   content_text AS contentText,
                   uploaded_by AS uploadedBy,
                   created_at AS createdAt,
                   updated_at AS updatedAt
            FROM papers
            WHERE id = #{id}
            """)
    PaperEntity findById(@Param("id") Long id);

    @Select({
            "<script>",
            "SELECT id,",
            "       project_id AS projectId,",
            "       title,",
            "       category,",
            "       authors_text AS authorsText,",
            "       abstract_text AS abstractText,",
            "       source_url AS sourceUrl,",
            "       doi,",
            "       publication_year AS publicationYear,",
            "       original_filename AS originalFilename,",
            "       storage_path AS storagePath,",
            "       media_type AS mediaType,",
            "       file_size AS fileSize,",
            "       content_text AS contentText,",
            "       uploaded_by AS uploadedBy,",
            "       created_at AS createdAt,",
            "       updated_at AS updatedAt",
            "FROM papers",
            "WHERE project_id = #{projectId}",
            "<if test='keyword != null and keyword != \"\"'>",
            "AND (LOWER(title) LIKE CONCAT('%', LOWER(#{keyword}), '%')",
            "OR LOWER(COALESCE(authors_text, '')) LIKE CONCAT('%', LOWER(#{keyword}), '%')",
            "OR LOWER(COALESCE(category, '')) LIKE CONCAT('%', LOWER(#{keyword}), '%'))",
            "</if>",
            "<if test='category != null and category != \"\"'>",
            "AND category = #{category}",
            "</if>",
            "ORDER BY created_at DESC, id DESC",
            "</script>"
    })
    List<PaperEntity> findByProjectId(@Param("projectId") Long projectId, @Param("keyword") String keyword, @Param("category") String category);

    @Update("""
            UPDATE papers
            SET title = #{title}, category = #{category}, authors_text = #{authorsText}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    void updateMetadata(PaperEntity paper);

    @Delete("DELETE FROM papers WHERE id = #{id}")
    void deleteById(@Param("id") Long id);

    @Select("""
            SELECT COUNT(*)
            FROM papers p
            JOIN project_members pm ON pm.project_id = p.project_id
            WHERE pm.user_id = #{userId}
            """)
    int countForUser(@Param("userId") Long userId);

    @Select("""
            SELECT p.id,
                   p.project_id AS projectId,
                   p.title,
                   p.category,
                   p.authors_text AS authorsText,
                   p.abstract_text AS abstractText,
                   p.source_url AS sourceUrl,
                   p.doi,
                   p.publication_year AS publicationYear,
                   p.original_filename AS originalFilename,
                   p.storage_path AS storagePath,
                   p.media_type AS mediaType,
                   p.file_size AS fileSize,
                   p.content_text AS contentText,
                   p.uploaded_by AS uploadedBy,
                   p.created_at AS createdAt,
                   p.updated_at AS updatedAt
            FROM papers p
            JOIN project_members pm ON pm.project_id = p.project_id
            WHERE pm.user_id = #{userId}
            ORDER BY p.created_at DESC, p.id DESC
            LIMIT 5
            """)
    List<PaperEntity> findRecentForUser(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT p.id,
                   p.project_id AS projectId,
                   p.title,
                   p.category,
                   p.authors_text AS authorsText,
                   p.abstract_text AS abstractText,
                   p.source_url AS sourceUrl,
                   p.doi,
                   p.publication_year AS publicationYear,
                   p.original_filename AS originalFilename,
                   p.storage_path AS storagePath,
                   p.media_type AS mediaType,
                   p.file_size AS fileSize,
                   p.content_text AS contentText,
                   p.uploaded_by AS uploadedBy,
                   p.created_at AS createdAt,
                   p.updated_at AS updatedAt
            FROM papers p
            JOIN project_members pm ON pm.project_id = p.project_id
            WHERE pm.user_id = #{userId}
            ORDER BY p.created_at DESC, p.id DESC
            """)
    List<PaperEntity> findAllForUser(@Param("userId") Long userId);
}