package com.taskboard.controller;

import com.taskboard.dto.ApiResponse;
import com.taskboard.dto.request.AuthRequest;
import com.taskboard.security.UserPrincipal;
import com.taskboard.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Auth controller — handles registration, login, token refresh, logout, profile.
 * Routes + controller merged into one file (Spring Boot pattern).
 * Equivalent of Node.js auth.routes.js + auth.controller.js
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user", description = "Creates a new user account and returns JWT tokens")
    public ResponseEntity<ApiResponse> register(@Valid @RequestBody AuthRequest.Register request) {
        Map<String, Object> result = authService.register(request);
        return ResponseEntity.status(201)
                .body(ApiResponse.success("User registered successfully", result));
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticate with email/password, returns JWT tokens")
    public ResponseEntity<ApiResponse> login(@Valid @RequestBody AuthRequest.Login request) {
        Map<String, Object> result = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", result));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse> refresh(@Valid @RequestBody AuthRequest.RefreshToken request) {
        Map<String, String> tokens = authService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", tokens));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(@RequestBody AuthRequest.Logout request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }

    /**
     * Protected route — requires valid JWT.
     * @AuthenticationPrincipal injects the authenticated user (equivalent of req.user in Node.js).
     */
    @GetMapping("/profile")
    @Operation(summary = "Get profile", description = "Returns the authenticated user's profile with workspace counts")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ApiResponse> getProfile(@AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> profile = authService.getProfile(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Profile fetched", Map.of("user", profile)));
    }
}
