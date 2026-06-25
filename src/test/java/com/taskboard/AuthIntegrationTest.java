package com.taskboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskboard.dto.request.AuthRequest;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Auth integration tests — equivalent of Node.js tests/auth.test.js
 *
 * Uses MockMvc (Spring's equivalent of Supertest) to make real HTTP requests
 * against the full Spring application context.
 *
 * @SpringBootTest — loads the complete application context
 * @AutoConfigureMockMvc — auto-configures MockMvc for HTTP testing
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String TEST_EMAIL = "authtest_" + System.currentTimeMillis() + "@test.com";
    private static final String TEST_PASSWORD = "TestPassword123";
    private static final String TEST_NAME = "Test User";
    private static String accessToken;
    private static String refreshToken;

    // ==================== REGISTER ====================
    @Test
    @Order(1)
    void shouldRegisterNewUser() throws Exception {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail(TEST_EMAIL);
        request.setPassword(TEST_PASSWORD);
        request.setName(TEST_NAME);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.data.user.email").value(TEST_EMAIL))
                .andExpect(jsonPath("$.data.user.name").value(TEST_NAME))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                // Password should NOT be in response
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn();

        // Store tokens for subsequent tests
        String json = result.getResponse().getContentAsString();
        var responseMap = objectMapper.readValue(json, java.util.Map.class);
        var data = (java.util.Map<?, ?>) responseMap.get("data");
        accessToken = (String) data.get("accessToken");
        refreshToken = (String) data.get("refreshToken");
    }

    @Test
    @Order(2)
    void shouldRejectDuplicateEmail() throws Exception {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail(TEST_EMAIL);
        request.setPassword(TEST_PASSWORD);
        request.setName(TEST_NAME);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(3)
    void shouldValidateEmailFormat() throws Exception {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail("not-an-email");
        request.setPassword(TEST_PASSWORD);
        request.setName(TEST_NAME);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors").isNotEmpty());
    }

    @Test
    @Order(4)
    void shouldRejectWeakPassword() throws Exception {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail("weak_" + System.currentTimeMillis() + "@test.com");
        request.setPassword("short");
        request.setName(TEST_NAME);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isNotEmpty());
    }

    // ==================== LOGIN ====================
    @Test
    @Order(5)
    void shouldLoginWithCorrectCredentials() throws Exception {
        AuthRequest.Login request = new AuthRequest.Login();
        request.setEmail(TEST_EMAIL);
        request.setPassword(TEST_PASSWORD);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());
    }

    @Test
    @Order(6)
    void shouldRejectIncorrectPassword() throws Exception {
        AuthRequest.Login request = new AuthRequest.Login();
        request.setEmail(TEST_EMAIL);
        request.setPassword("WrongPassword123");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ==================== PROFILE (Protected) ====================
    @Test
    @Order(7)
    void shouldReturnProfileWithValidToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/profile")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.email").value(TEST_EMAIL));
    }

    @Test
    @Order(8)
    void shouldRejectRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(9)
    void shouldRejectInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/profile")
                .header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isUnauthorized());
    }

    // ==================== TOKEN REFRESH ====================
    @Test
    @Order(10)
    void shouldRefreshTokenSuccessfully() throws Exception {
        AuthRequest.RefreshToken request = new AuthRequest.RefreshToken();
        request.setRefreshToken(refreshToken);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        // New refresh token should be different (rotation)
        String json = result.getResponse().getContentAsString();
        var responseMap = objectMapper.readValue(json, java.util.Map.class);
        var data = (java.util.Map<?, ?>) responseMap.get("data");
        String newRefreshToken = (String) data.get("refreshToken");
        Assertions.assertNotEquals(refreshToken, newRefreshToken);
    }

    @Test
    @Order(11)
    void shouldRejectReusedRefreshToken() throws Exception {
        // The old refresh token was consumed in the previous test
        AuthRequest.RefreshToken request = new AuthRequest.RefreshToken();
        request.setRefreshToken(refreshToken);

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }
}
