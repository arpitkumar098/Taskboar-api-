package com.taskboard.controller;

import com.taskboard.dto.ApiResponse;
import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.security.UserPrincipal;
import com.taskboard.service.CardService;
import com.taskboard.websocket.BoardWebSocketHandler;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Card controller — card CRUD, move/reorder, assign, comment, checklist.
 * The richest controller with 9 endpoints.
 * Equivalent of Node.js card.routes.js + card.controller.js
 */
@RestController
@RequestMapping("/api/v1/cards")
@RequiredArgsConstructor
@Tag(name = "Cards")
@SecurityRequirement(name = "bearerAuth")
public class CardController {

    private final CardService cardService;
    private final BoardWebSocketHandler webSocketHandler;

    @PostMapping
    public ResponseEntity<ApiResponse> create(
            @Valid @RequestBody ResourceRequest.CreateCard request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> card = cardService.create(request, user.getId());
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Card created", Map.of("card", card)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getById(
            @PathVariable String id, @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> card = cardService.getById(id, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Card fetched", Map.of("card", card)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> update(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.UpdateCard request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> card = cardService.update(id, request, user.getId());
        String boardId = (String) card.remove("_boardId");
        if (boardId != null) {
            webSocketHandler.emitBoardEvent(boardId, "card:updated",
                    Map.of("card", card, "updatedBy", user.getName()));
        }
        return ResponseEntity.ok(ApiResponse.success("Card updated", Map.of("card", card)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> delete(
            @PathVariable String id, @AuthenticationPrincipal UserPrincipal user) {
        String boardId = cardService.delete(id, user.getId());
        webSocketHandler.emitBoardEvent(boardId, "card:deleted",
                Map.of("cardId", id, "deletedBy", user.getName()));
        return ResponseEntity.ok(ApiResponse.success("Card deleted"));
    }

    @PutMapping("/{id}/move")
    public ResponseEntity<ApiResponse> moveCard(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.MoveCard request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> result = cardService.moveCard(id, request, user.getId());
        String boardId = (String) result.get("boardId");
        webSocketHandler.emitBoardEvent(boardId, "card:moved",
                Map.of("card", result.get("card"),
                        "fromColumnId", result.get("fromColumnId"),
                        "toColumnId", result.get("toColumnId"),
                        "movedBy", user.getName()));
        return ResponseEntity.ok(ApiResponse.success("Card moved", result));
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<ApiResponse> assignUser(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.AssignUser request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> assignment = cardService.assignUser(id, request, user.getId());
        return ResponseEntity.status(201)
                .body(ApiResponse.success("User assigned", Map.of("assignment", assignment)));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<ApiResponse> addComment(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.AddComment request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> comment = cardService.addComment(id, request, user.getId());
        String boardId = (String) comment.remove("_boardId");
        if (boardId != null) {
            webSocketHandler.emitBoardEvent(boardId, "comment:added", Map.of("comment", comment));
        }
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Comment added", Map.of("comment", comment)));
    }

    @PostMapping("/{id}/checklist")
    public ResponseEntity<ApiResponse> addChecklistItem(
            @PathVariable String id,
            @Valid @RequestBody ResourceRequest.AddChecklistItem request,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> item = cardService.addChecklistItem(id, request, user.getId());
        return ResponseEntity.status(201)
                .body(ApiResponse.success("Checklist item added", Map.of("item", item)));
    }

    @PatchMapping("/checklist/{itemId}/toggle")
    public ResponseEntity<ApiResponse> toggleChecklistItem(
            @PathVariable String itemId,
            @AuthenticationPrincipal UserPrincipal user) {
        Map<String, Object> item = cardService.toggleChecklistItem(itemId, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Checklist item toggled", Map.of("item", item)));
    }
}
