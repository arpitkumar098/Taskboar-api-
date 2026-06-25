package com.taskboard.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger configuration — generates interactive API documentation.
 * Access at: /swagger-ui.html
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "TaskBoard API",
                version = "1.0.0",
                description = """
                        Real-time collaborative task management API built with Spring Boot 3.4.
                        
                        Features:
                        - JWT authentication with refresh token rotation
                        - Role-based access control (ADMIN, MEMBER, VIEWER)
                        - Kanban boards with drag-and-drop card management
                        - Real-time WebSocket updates (STOMP)
                        - Comments, checklists, and activity audit log
                        """,
                contact = @Contact(name = "TaskBoard", url = "https://github.com/taskboard")
        ),
        servers = {
                @Server(url = "http://localhost:3000", description = "Local Development")
        },
        tags = {
                @Tag(name = "Auth", description = "Authentication — register, login, refresh tokens, profile"),
                @Tag(name = "Workspaces", description = "Workspace management — CRUD, member management"),
                @Tag(name = "Boards", description = "Kanban boards — CRUD, columns, activity feed"),
                @Tag(name = "Cards", description = "Card management — CRUD, move, assign, comments, checklist"),
                @Tag(name = "Health", description = "Server health and API info")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER,
        description = "JWT access token — obtain from POST /api/v1/auth/login"
)
public class OpenApiConfig {
}
