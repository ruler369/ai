package org.example.ai.platform.auth.service;

import org.example.ai.platform.auth.dto.AuthResponse;
import org.example.ai.platform.auth.dto.LoginRequest;
import org.example.ai.platform.auth.dto.RegisterRequest;
import org.example.ai.platform.security.JwtTokenService;
import org.example.ai.platform.user.dto.UserResponse;
import org.example.ai.platform.user.model.UserEntity;
import org.example.ai.platform.user.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    public AuthResponse register(RegisterRequest request) {
        userService.ensureUsernameAndEmailAvailable(request.username(), request.email());

        UserEntity user = new UserEntity();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setDisplayName(request.displayName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus("active");

        UserEntity savedUser = userService.save(user);
        return toAuthResponse(savedUser);
    }

    public AuthResponse login(LoginRequest request) {
        UserEntity user = userService.getByIdentifier(request.identifier());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(UNAUTHORIZED, "Invalid credentials");
        }

        return toAuthResponse(user);
    }

    private AuthResponse toAuthResponse(UserEntity user) {
        String token = jwtTokenService.createToken(user.getId(), user.getUsername());
        return new AuthResponse(token, UserResponse.from(user));
    }
}