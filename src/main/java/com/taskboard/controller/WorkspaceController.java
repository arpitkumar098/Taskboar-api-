package com.taskboard.controller;

import com.taskboard.dto.ApiResponse;
import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.security.UserPrincipal;
import com.taskboard.service.WorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Workspace controller — workspace CRUD + member management.
 * All endpoints require authentication (SecurityConfig handles this).
 * Equivalent of Node.js workspace.routes.js + workspace.controller.js
 */
@RestController
@RequestMapping("/api/v1/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspaces")
@SecurityRequirement(name = "bearerAuth")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @PostMapping
    public ResponseEntity<ApiResponse> create(
            @Valid @RequestBody ResourceRequest.CreateWorkspace request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> workspace = workspaceService.create(request, user.getId());
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Workspace created", Map.of("workspace", workspace)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getMyWorkspaces(@AuthenticationPrincipal UserPrincipal user) {
        List<Map<String, Object>> workspaces = workspaceService.getUserWorkspaces(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Workspaces fetched", Map.of("workspaces", workspaces)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getById(
            @PathVariable String id, @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> workspace = workspaceService.getById(id, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Workspace fetched", Map.of("workspace", workspace)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> update(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.CreateWorkspace request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> workspace = workspaceService.update(id, request, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Workspace updated", Map.of("workspace", workspace)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> delete(
            @PathVariable String id, @AuthenticationPrincipal UserPrincipal user) {
        workspaceService.delete(id, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Workspace deleted"));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<ApiResponse> addMember(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.AddMember request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> member = workspaceService.addMember(id, request, user.getId());
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Member added", Map.of("member", member)));
    }
}
