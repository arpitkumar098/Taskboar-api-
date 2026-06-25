package com.taskboard.service;

import com.taskboard.dto.request.AuthRequest;
import com.taskboard.entity.RefreshToken;
import com.taskboard.entity.User;
import com.taskboard.exception.AppException;
import com.taskboard.repository.RefreshTokenRepository;
import com.taskboard.repository.UserRepository;
import com.taskboard.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Auth business logic — equivalent of Node.js auth.service.js
 * All auth logic lives here (not in controllers).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${app.jwt.refresh-token-expiry-ms}")
    private long refreshTokenExpiryMs;

    /**
     * Register a new user.
     */
    @Transactional
    public Map<String, Object> register(AuthRequest.Register request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw AppException.conflict("User with this email already exists");
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .build();
        userRepository.save(user);

        log.info("New user registered: {}", request.getEmail());

        Map<String, String> tokens = generateTokenPair(user);
        return Map.of(
                "user", safeUserMap(user),
                "accessToken", tokens.get("accessToken"),
                "refreshToken", tokens.get("refreshToken")
        );
    }

    /**
     * Login an existing user.
     */
    @Transactional
    public Map<String, Object> login(AuthRequest.Login request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> AppException.unauthorized("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw AppException.unauthorized("Invalid email or password");
        }

        log.info("User logged in: {}", request.getEmail());

        // Clean up expired refresh tokens
        refreshTokenRepository.deleteExpiredByUserId(user.getId(), LocalDateTime.now());

        Map<String, String> tokens = generateTokenPair(user);
        return Map.of(
                "user", safeUserMap(user),
                "accessToken", tokens.get("accessToken"),
                "refreshToken", tokens.get("refreshToken")
        );
    }

    /**
     * Refresh access token using a valid refresh token (rotation).
     * Old token is consumed, new token pair is issued.
     */
    @Transactional
    public Map<String, String> refreshToken(String oldRefreshToken) {
        RefreshToken storedToken = refreshTokenRepository.findByToken(oldRefreshToken)
                .orElseThrow(() -> {
                    log.warn("Refresh token reuse detected!");
                    return AppException.unauthorized("Invalid refresh token. Please login again.");
                });

        if (LocalDateTime.now().isAfter(storedToken.getExpiresAt())) {
            refreshTokenRepository.delete(storedToken);
            throw AppException.unauthorized("Refresh token expired. Please login again.");
        }

        // Delete old token (ROTATION — one-time use)
        refreshTokenRepository.delete(storedToken);

        // Increment tokenVersion (invalidates all existing access tokens)
        User user = storedToken.getUser();
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);

        log.info("Token refreshed for user: {}", user.getEmail());
        return generateTokenPair(user);
    }

    /**
     * Logout — invalidate the refresh token.
     */
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null) {
            refreshTokenRepository.deleteByToken(refreshToken);
        }
        log.info("User logged out");
    }

    /**
     * Get user profile with workspace counts.
     */
    public Map<String, Object> getProfile(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("User not found"));

        Map<String, Object> profile = new java.util.HashMap<>(safeUserMap(user));
        profile.put("ownedWorkspacesCount", userRepository.countOwnedWorkspaces(userId));
        profile.put("membershipsCount", userRepository.countMemberships(userId));
        return profile;
    }

    // ==================== PRIVATE HELPERS ====================

    /**
     * Generate access token (JWT) + refresh token (UUID stored in DB).
     */
    private Map<String, String> generateTokenPair(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getEmail(), user.getName(), user.getTokenVersion());

        String refreshToken = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(refreshTokenExpiryMs / 1000);

        RefreshToken rt = RefreshToken.builder()
                .token(refreshToken)
                .user(user)
                .expiresAt(expiresAt)
                .build();
        refreshTokenRepository.save(rt);

        return Map.of("accessToken", accessToken, "refreshToken", refreshToken);
    }

    /**
     * Return user data without sensitive fields (password, tokenVersion).
     */
    private Map<String, Object> safeUserMap(User user) {
        return Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "name", user.getName(),
                "createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : ""
        );
    }
}
