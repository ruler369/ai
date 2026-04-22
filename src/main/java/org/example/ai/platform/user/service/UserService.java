package org.example.ai.platform.user.service;

import org.example.ai.platform.user.mapper.UserMapper;
import org.example.ai.platform.user.model.UserEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class UserService {

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public UserEntity getRequiredUser(Long id) {
        UserEntity user = userMapper.findById(id);
        if (user == null) {
            throw new ResponseStatusException(NOT_FOUND, "User not found");
        }
        return user;
    }

    public UserEntity getByUsername(String username) {
        return userMapper.findByUsername(username);
    }

    public UserEntity getByIdentifier(String identifier) {
        return userMapper.findByIdentifier(identifier);
    }

    public void ensureUsernameAndEmailAvailable(String username, String email) {
        if (userMapper.findByUsername(username) != null) {
            throw new ResponseStatusException(CONFLICT, "Username already exists");
        }
        if (userMapper.findByEmail(email) != null) {
            throw new ResponseStatusException(CONFLICT, "Email already exists");
        }
    }

    public UserEntity save(UserEntity user) {
        userMapper.insert(user);
        return user;
    }

    public UserEntity updateProfile(UserEntity user) {
        userMapper.updateProfile(user);
        return getRequiredUser(user.getId());
    }
}