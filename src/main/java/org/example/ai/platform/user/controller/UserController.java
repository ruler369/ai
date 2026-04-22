package org.example.ai.platform.user.controller;

import org.example.ai.platform.security.SecurityUtils;
import org.example.ai.platform.storage.FileStorageService;
import org.example.ai.platform.user.dto.UserResponse;
import org.example.ai.platform.user.model.UserEntity;
import org.example.ai.platform.user.service.UserService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final SecurityUtils securityUtils;
    private final FileStorageService fileStorageService;

    public UserController(UserService userService, SecurityUtils securityUtils, FileStorageService fileStorageService) {
        this.userService = userService;
        this.securityUtils = securityUtils;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/me")
    public UserResponse me() {
        return UserResponse.from(userService.getRequiredUser(securityUtils.currentUserId()));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse uploadAvatar(@RequestParam("file") MultipartFile file) {
        UserEntity user = userService.getRequiredUser(securityUtils.currentUserId());
        if (user.getAvatarPath() != null) {
            fileStorageService.deleteIfExists(user.getAvatarPath());
        }
        FileStorageService.StoredFile storedFile = fileStorageService.store("avatars", file);
        user.setAvatarPath(storedFile.relativePath());
        return UserResponse.from(userService.updateProfile(user));
    }
}