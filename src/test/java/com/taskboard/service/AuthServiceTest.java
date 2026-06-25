package com.taskboard.service;

import com.taskboard.dto.request.AuthRequest;
import com.taskboard.entity.RefreshToken;
import com.taskboard.entity.User;
import com.taskboard.exception.AppException;
import com.taskboard.repository.RefreshTokenRepository;
import com.taskboard.repository.UserRepository;
import com.taskboard.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AuthService unit tests — 8 tests covering registration, login,
 * token refresh, profile, and edge cases.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;

    @InjectMocks private AuthService authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        // Inject @Value field that would normally come from application.yml
        ReflectionTestUtils.setField(authService, "refreshTokenExpiryMs", 604800000L);

        testUser = User.builder()
                .id("user-123")
                .email("arpit@test.com")
                .password("$2a$12$hashedPasswordHere")
                .name("Arpit")
                .tokenVersion(0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ==================== REGISTRATION ====================
    @Nested
    @DisplayName("Register")
    class RegisterTests {

        @Test
        @DisplayName("Should register a new user successfully")
        void register_success() {
            AuthRequest.Register request = new AuthRequest.Register();
            request.setEmail("new@test.com");
            request.setPassword("StrongPass1");
            request.setName("New User");

            when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
            when(passwordEncoder.encode("StrongPass1")).thenReturn("$2a$12$hashed");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> {
                User u = inv.getArgument(0);
                u.setId("new-user-id");
                u.setCreatedAt(LocalDateTime.now());
                return u;
            });
            when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), anyString(), anyInt()))
                    .thenReturn("access-token-123");
            when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

            Map<String, Object> result = authService.register(request);

            assertThat(result).containsKey("accessToken");
            assertThat(result).containsKey("refreshToken");
            assertThat(result).containsKey("user");
            verify(userRepository).save(any(User.class));
            verify(passwordEncoder).encode("StrongPass1");
        }

        @Test
        @DisplayName("Should reject duplicate email with 409 Conflict")
        void register_duplicateEmail() {
            AuthRequest.Register request = new AuthRequest.Register();
            request.setEmail("arpit@test.com");
            request.setPassword("StrongPass1");
            request.setName("Arpit");

            when(userRepository.existsByEmail("arpit@test.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("already exists");
        }
    }

    // ==================== LOGIN ====================
    @Nested
    @DisplayName("Login")
    class LoginTests {

        @Test
        @DisplayName("Should login with correct credentials")
        void login_success() {
            AuthRequest.Login request = new AuthRequest.Login();
            request.setEmail("arpit@test.com");
            request.setPassword("CorrectPassword1");

            when(userRepository.findByEmail("arpit@test.com")).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("CorrectPassword1", testUser.getPassword())).thenReturn(true);
            when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), anyString(), anyInt()))
                    .thenReturn("access-token");
            when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Map<String, Object> result = authService.login(request);

            assertThat(result).containsKey("accessToken");
            assertThat(result).containsKey("user");
        }

        @Test
        @DisplayName("Should reject wrong password with 401")
        void login_wrongPassword() {
            AuthRequest.Login request = new AuthRequest.Login();
            request.setEmail("arpit@test.com");
            request.setPassword("WrongPass1");

            when(userRepository.findByEmail("arpit@test.com")).thenReturn(Optional.of(testUser));
            when(passwordEncoder.matches("WrongPass1", testUser.getPassword())).thenReturn(false);

            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("Invalid email or password");
        }

        @Test
        @DisplayName("Should reject non-existent email with 401")
        void login_emailNotFound() {
            AuthRequest.Login request = new AuthRequest.Login();
            request.setEmail("ghost@test.com");
            request.setPassword("SomePass1");

            when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("Invalid email or password");
        }
    }

    // ==================== TOKEN REFRESH ====================
    @Nested
    @DisplayName("Refresh Token")
    class RefreshTokenTests {

        @Test
        @DisplayName("Should refresh token successfully and rotate")
        void refreshToken_success() {
            RefreshToken storedToken = RefreshToken.builder()
                    .id("rt-1")
                    .token("valid-refresh-token")
                    .user(testUser)
                    .expiresAt(LocalDateTime.now().plusDays(7))
                    .build();

            when(refreshTokenRepository.findByToken("valid-refresh-token"))
                    .thenReturn(Optional.of(storedToken));
            when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), anyString(), anyInt()))
                    .thenReturn("new-access-token");
            when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(userRepository.save(any())).thenReturn(testUser);

            Map<String, String> result = authService.refreshToken("valid-refresh-token");

            assertThat(result).containsKey("accessToken");
            assertThat(result).containsKey("refreshToken");
            // Old token should be deleted (rotation)
            verify(refreshTokenRepository).delete(storedToken);
        }

        @Test
        @DisplayName("Should reject reused/invalid refresh token")
        void refreshToken_reuse() {
            when(refreshTokenRepository.findByToken("invalid-token"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.refreshToken("invalid-token"))
                    .isInstanceOf(AppException.class);
        }
    }

    // ==================== PROFILE ====================
    @Nested
    @DisplayName("Profile")
    class ProfileTests {

        @Test
        @DisplayName("Should return profile with workspace counts")
        void getProfile_success() {
            when(userRepository.findById("user-123")).thenReturn(Optional.of(testUser));
            when(userRepository.countOwnedWorkspaces("user-123")).thenReturn(3L);
            when(userRepository.countMemberships("user-123")).thenReturn(5L);

            Map<String, Object> profile = authService.getProfile("user-123");

            assertThat(profile).containsEntry("ownedWorkspacesCount", 3L);
            assertThat(profile).containsEntry("membershipsCount", 5L);
            assertThat(profile).containsKey("name");
        }

        @Test
        @DisplayName("Should throw 404 for non-existent user")
        void getProfile_notFound() {
            when(userRepository.findById("ghost-id")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.getProfile("ghost-id"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("not found");
        }
    }
}
