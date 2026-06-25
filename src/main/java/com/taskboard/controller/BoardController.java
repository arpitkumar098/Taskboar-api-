package com.taskboard.controller;

import com.taskboard.dto.ApiResponse;
import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.security.UserPrincipal;
import com.taskboard.service.BoardService;
import com.taskboard.websocket.BoardWebSocketHandler;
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
 * Board controller — board CRUD, column management, activity feed.
 * Emits WebSocket events after successful mutations.
 * Equivalent of Node.js board.routes.js + board.controller.js
 */
@RestController
@RequestMapping("/api/v1/boards")
@RequiredArgsConstructor
@Tag(name = "Boards")
@SecurityRequirement(name = "bearerAuth")
public class BoardController {

    private final BoardService boardService;
    private final BoardWebSocketHandler webSocketHandler;

    @PostMapping
    public ResponseEntity<ApiResponse> create(
            @Valid @RequestBody ResourceRequest.CreateBoard request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> board = boardService.create(request, user.getId());
        webSocketHandler.emitBoardEvent(request.getWorkspaceId(), "board:created",
                Map.of("board", board, "createdBy", user.getName()));
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Board created", Map.of("board", board)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getById(
            @PathVariable String id,
            @RequestParam(defaultValue = "1") int cardPage,
            @RequestParam(defaultValue = "50") int cardLimit,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> board = boardService.getById(id, user.getId(), cardPage, cardLimit);
        return ResponseEntity.ok(ApiResponse.success("Board fetched", Map.of("board", board)));
    }

    @GetMapping("/workspace/{workspaceId}")
    public ResponseEntity<ApiResponse> getByWorkspace(
            @PathVariable String workspaceId,
            @AuthenticationPrincipal UserPrincipal user) {
        List<Map<String, Object>> boards = boardService.getByWorkspace(workspaceId, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Boards fetched", Map.of("boards", boards)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> delete(
            @PathVariable String id, @AuthenticationPrincipal UserPrincipal user) {
        boardService.delete(id, user.getId());
        webSocketHandler.emitBoardEvent(id, "board:deleted", Map.of("boardId", id));
        return ResponseEntity.ok(ApiResponse.success("Board deleted"));
    }

    @PostMapping("/{id}/columns")
    public ResponseEntity<ApiResponse> addColumn(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.AddColumn request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> column = boardService.addColumn(id, request, user.getId());
        webSocketHandler.emitBoardEvent(id, "column:created", Map.of("column", column));
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Column added", Map.of("column", column)));
    }

    @PutMapping("/{id}/columns/reorder")
    public ResponseEntity<ApiResponse> reorderColumns(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.ReorderColumns request,
            @AuthenticationPrincipal UserPrincipal user) {
        boardService.reorderColumns(id, request.getColumnOrder(), user.getId());
        return ResponseEntity.ok(ApiResponse.success("Columns reordered"));
    }

    @GetMapping("/{id}/activity")
    public ResponseEntity<ApiResponse> getActivity(
            @PathVariable String id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> activity = boardService.getActivity(id, user.getId(), page, limit);
        return ResponseEntity.ok(ApiResponse.success("Activity fetched", activity));
    }
}
