package org.example.ai.platform.user.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.example.ai.platform.user.model.UserEntity;

@Mapper
public interface UserMapper {

    @Insert("""
            INSERT INTO users(username, email, display_name, password_hash, avatar_path, status, created_at, updated_at)
            VALUES(#{username}, #{email}, #{displayName}, #{passwordHash}, #{avatarPath}, #{status}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(UserEntity user);

    @Select("""
            SELECT id,
                   username,
                   email,
                   display_name AS displayName,
                   password_hash AS passwordHash,
                   avatar_path AS avatarPath,
                   status,
                   created_at AS createdAt,
                   updated_at AS updatedAt
            FROM users
            WHERE id = #{id}
            """)
    UserEntity findById(@Param("id") Long id);

    @Select("""
            SELECT id,
                   username,
                   email,
                   display_name AS displayName,
                   password_hash AS passwordHash,
                   avatar_path AS avatarPath,
                   status,
                   created_at AS createdAt,
                   updated_at AS updatedAt
            FROM users
            WHERE username = #{username}
            """)
    UserEntity findByUsername(@Param("username") String username);

    @Select("""
            SELECT id,
                   username,
                   email,
                   display_name AS displayName,
                   password_hash AS passwordHash,
                   avatar_path AS avatarPath,
                   status,
                   created_at AS createdAt,
                   updated_at AS updatedAt
            FROM users
            WHERE email = #{email}
            """)
    UserEntity findByEmail(@Param("email") String email);

    @Select("""
            SELECT id,
                   username,
                   email,
                   display_name AS displayName,
                   password_hash AS passwordHash,
                   avatar_path AS avatarPath,
                   status,
                   created_at AS createdAt,
                   updated_at AS updatedAt
            FROM users
            WHERE username = #{identifier} OR email = #{identifier}
            """)
    UserEntity findByIdentifier(@Param("identifier") String identifier);

    @Update("""
            UPDATE users
            SET display_name = #{displayName},
                avatar_path = #{avatarPath},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    void updateProfile(UserEntity user);
}