package com.taskboard.controller;

import com.taskboard.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@Tag(name = "Health")
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<ApiResponse> health() {
        return ResponseEntity.ok(ApiResponse.success("OK", Map.of(
                "status", "healthy",
                "timestamp", Instant.now().toString(),
                "uptime", ManagementFactory_getUptime()
        )));
    }

    @GetMapping({"/", "/api", "/api/v1"})
    public ResponseEntity<ApiResponse> apiInfo() {
        return ResponseEntity.ok(ApiResponse.success("TaskBoard API", Map.of(
                "version", "1.0.0",
                "documentation", "/api/v1",
                "framework", "Spring Boot 3.4",
                "endpoints", Map.of(
                        "auth", "/api/v1/auth",
                        "workspaces", "/api/v1/workspaces",
                        "boards", "/api/v1/boards",
                        "cards", "/api/v1/cards",
                        "health", "/health"
                )
        )));
    }

    private String ManagementFactory_getUptime() {
        long uptime = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime();
        long seconds = uptime / 1000;
        return String.format("%dd %dh %dm %ds", seconds / 86400, (seconds % 86400) / 3600,
                (seconds % 3600) / 60, seconds % 60);
    }
}
