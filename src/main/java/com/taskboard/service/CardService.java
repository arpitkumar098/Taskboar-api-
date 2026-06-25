package com.taskboard.service;

import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.entity.*;
import com.taskboard.exception.AppException;
import com.taskboard.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Card service — equivalent of Node.js card.service.js
 * The MOST complex service: card CRUD, move/reorder, assign, comment, checklist.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CardService {

    private final CardRepository cardRepository;
    private final ColumnRepository columnRepository;
    private final CardAssigneeRepository assigneeRepository;
    private final CommentRepository commentRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final UserRepository userRepository;
    private final BoardService boardService;
    private final WorkspaceService workspaceService;
    private final NotificationService notificationService;

    /**
     * Create a card in a column.
     */
    @Transactional
    public Map<String, Object> create(ResourceRequest.CreateCard request, String userId) {
        BoardColumn column = columnRepository.findById(request.getColumnId())
                .orElseThrow(() -> AppException.notFound("Column not found"));

        Board board = column.getBoard();
        boardService.verifyBoardAccess(board, userId);

        Integer maxPosition = cardRepository.findMaxPositionByColumnId(column.getId());
        Card card = Card.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .column(column)
                .position(maxPosition + 1)
                .priority(request.getPriority() != null ? request.getPriority() : com.taskboard.enums.Priority.MEDIUM)
                .dueDate(request.getDueDate())
                .build();
        cardRepository.save(card);

        boardService.recordActivity(board, userId, "CARD_CREATED", "card", card.getId(),
                Map.of("cardTitle", card.getTitle(), "columnName", column.getName()));

        log.info("Card created: {} in column {}", card.getTitle(), column.getName());
        return cardToMap(card);
    }

    /**
     * Get card details.
     */
    public Map<String, Object> getById(String cardId, String userId) {
        Card card = getCardOrThrow(cardId);
        boardService.verifyBoardAccess(card.getColumn().getBoard(), userId);

        Map<String, Object> result = cardToDetailMap(card);
        return result;
    }

    /**
     * Update card fields.
     */
    @Transactional
    public Map<String, Object> update(String cardId, ResourceRequest.UpdateCard request, String userId) {
        Card card = getCardOrThrow(cardId);
        boardService.verifyBoardAccess(card.getColumn().getBoard(), userId);

        if (request.getTitle() != null) card.setTitle(request.getTitle());
        if (request.getDescription() != null) card.setDescription(request.getDescription());
        if (request.getPriority() != null) card.setPriority(request.getPriority());
        if (request.getDueDate() != null) card.setDueDate(request.getDueDate());
        cardRepository.save(card);

        boardService.recordActivity(card.getColumn().getBoard(), userId, "CARD_UPDATED",
                "card", card.getId(), Map.of("cardTitle", card.getTitle()));

        Map<String, Object> result = cardToMap(card);
        result.put("_boardId", card.getColumn().getBoard().getId());
        return result;
    }

    /**
     * Delete a card.
     */
    @Transactional
    public String delete(String cardId, String userId) {
        Card card = getCardOrThrow(cardId);
        Board board = card.getColumn().getBoard();
        boardService.verifyBoardAccess(board, userId);

        // Close gap in column
        cardRepository.decrementPositionsAbove(card.getColumn().getId(), card.getPosition());
        cardRepository.delete(card);

        boardService.recordActivity(board, userId, "CARD_DELETED", "card", cardId,
                Map.of("cardTitle", card.getTitle()));

        return board.getId();
    }

    /**
     * Move card between columns or reorder within same column.
     * This is the MOST COMPLEX method — equivalent of the Node.js moveCard algorithm.
     */
    @Transactional
    public Map<String, Object> moveCard(String cardId, ResourceRequest.MoveCard request, String userId) {
        Card card = getCardOrThrow(cardId);
        Board board = card.getColumn().getBoard();
        boardService.verifyBoardAccess(board, userId);

        BoardColumn targetColumn = columnRepository.findById(request.getTargetColumnId())
                .orElseThrow(() -> AppException.notFound("Target column not found"));
        int targetPosition = request.getTargetPosition();

        String fromColumnName = card.getColumn().getName();
        String fromColumnId = card.getColumn().getId();

        if (!card.getColumn().getId().equals(targetColumn.getId())) {
            // ========== CROSS-COLUMN MOVE ==========
            // Step 1: Close gap in source column
            cardRepository.decrementPositionsAbove(card.getColumn().getId(), card.getPosition());
            // Step 2: Make space in target column
            cardRepository.incrementPositionsAtOrAbove(targetColumn.getId(), targetPosition);
            // Step 3: Place card
            card.setColumn(targetColumn);
            card.setPosition(targetPosition);
            cardRepository.save(card);
        } else {
            // ========== SAME-COLUMN REORDER ==========
            int oldPosition = card.getPosition();
            if (oldPosition < targetPosition) {
                // Moving DOWN: shift cards between old+1 and new UP by one
                cardRepository.shiftUpBetween(card.getColumn().getId(), oldPosition, targetPosition);
            } else if (oldPosition > targetPosition) {
                // Moving UP: shift cards between new and old-1 DOWN by one
                cardRepository.shiftDownBetween(card.getColumn().getId(), targetPosition, oldPosition);
            }
            card.setPosition(targetPosition);
            cardRepository.save(card);
        }

        boardService.recordActivity(board, userId, "CARD_MOVED", "card", card.getId(),
                Map.of("cardTitle", card.getTitle(), "from", fromColumnName, "to", targetColumn.getName()));

        log.info("Card moved: {} from {} to {}", card.getTitle(), fromColumnName, targetColumn.getName());

        return Map.of(
                "card", cardToMap(card),
                "boardId", board.getId(),
                "fromColumnId", fromColumnId,
                "toColumnId", targetColumn.getId()
        );
    }

    /**
     * Assign a user to a card.
     */
    @Transactional
    public Map<String, Object> assignUser(String cardId, ResourceRequest.AssignUser request, String userId) {
        Card card = getCardOrThrow(cardId);
        Board board = card.getColumn().getBoard();
        boardService.verifyBoardAccess(board, userId);

        // Verify assignee is workspace member
        User assignee = userRepository.findById(request.getUserId())
                .orElseThrow(() -> AppException.notFound("User not found"));
        workspaceService.checkMembership(board.getWorkspace().getId(), assignee.getId());

        CardAssignee assignment = CardAssignee.builder()
                .card(card)
                .user(assignee)
                .build();
        assigneeRepository.save(assignment);

        boardService.recordActivity(board, userId, "CARD_ASSIGNED", "card", card.getId(),
                Map.of("assigneeName", assignee.getName(), "cardTitle", card.getTitle()));

        // Async notification
        User assigner = userRepository.findById(userId).orElse(null);
        notificationService.sendTaskAssignedNotification(
                assignee.getEmail(), card.getTitle(),
                assigner != null ? assigner.getName() : "Someone");

        return Map.of("id", assignment.getId(),
                "user", Map.of("id", assignee.getId(), "name", assignee.getName()));
    }

    /**
     * Add a comment to a card.
     */
    @Transactional
    public Map<String, Object> addComment(String cardId, ResourceRequest.AddComment request, String userId) {
        Card card = getCardOrThrow(cardId);
        Board board = card.getColumn().getBoard();
        boardService.verifyBoardAccess(board, userId);

        User commenter = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("User not found"));

        Comment comment = Comment.builder()
                .content(request.getContent())
                .card(card)
                .user(commenter)
                .build();
        commentRepository.save(comment);

        boardService.recordActivity(board, userId, "COMMENT_ADDED", "card", card.getId(),
                Map.of("cardTitle", card.getTitle()));

        // Notify other assignees
        List<CardAssignee> otherAssignees = assigneeRepository.findByCardIdAndUserIdNot(cardId, userId);
        otherAssignees.forEach(a -> notificationService.sendCommentNotification(
                a.getUser().getEmail(), card.getTitle(), commenter.getName()));

        Map<String, Object> result = new HashMap<>();
        result.put("id", comment.getId());
        result.put("content", comment.getContent());
        result.put("createdAt", comment.getCreatedAt());
        result.put("user", Map.of("id", commenter.getId(), "name", commenter.getName()));
        result.put("_boardId", board.getId());
        return result;
    }

    /**
     * Add a checklist item to a card.
     */
    @Transactional
    public Map<String, Object> addChecklistItem(String cardId, ResourceRequest.AddChecklistItem request, String userId) {
        Card card = getCardOrThrow(cardId);
        boardService.verifyBoardAccess(card.getColumn().getBoard(), userId);

        Integer maxPosition = checklistItemRepository.findMaxPositionByCardId(cardId);
        ChecklistItem item = ChecklistItem.builder()
                .text(request.getText())
                .completed(false)
                .position(maxPosition + 1)
                .card(card)
                .build();
        checklistItemRepository.save(item);

        return Map.of("id", item.getId(), "text", item.getText(),
                "completed", item.getCompleted(), "position", item.getPosition());
    }

    /**
     * Toggle a checklist item.
     */
    @Transactional
    public Map<String, Object> toggleChecklistItem(String itemId, String userId) {
        ChecklistItem item = checklistItemRepository.findById(itemId)
                .orElseThrow(() -> AppException.notFound("Checklist item not found"));

        boardService.verifyBoardAccess(item.getCard().getColumn().getBoard(), userId);
        item.setCompleted(!item.getCompleted());
        checklistItemRepository.save(item);

        return Map.of("id", item.getId(), "text", item.getText(),
                "completed", item.getCompleted());
    }

    // ==================== PRIVATE HELPERS ====================

    private Card getCardOrThrow(String cardId) {
        return cardRepository.findById(cardId)
                .orElseThrow(() -> AppException.notFound("Card not found"));
    }

    private Map<String, Object> cardToMap(Card card) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", card.getId());
        map.put("title", card.getTitle());
        map.put("description", card.getDescription());
        map.put("position", card.getPosition());
        map.put("priority", card.getPriority().name());
        map.put("dueDate", card.getDueDate());
        return map;
    }

    private Map<String, Object> cardToDetailMap(Card card) {
        Map<String, Object> map = cardToMap(card);
        map.put("column", Map.of("id", card.getColumn().getId(), "name", card.getColumn().getName()));
        map.put("assignees", card.getAssignees().stream().map(a -> Map.of(
                "user", Map.of("id", a.getUser().getId(), "name", a.getUser().getName())
        )).toList());
        map.put("comments", card.getComments().stream().map(c -> Map.of(
                "id", c.getId(), "content", c.getContent(), "createdAt", c.getCreatedAt(),
                "user", Map.of("id", c.getUser().getId(), "name", c.getUser().getName())
        )).toList());
        map.put("checklist", card.getChecklist().stream().map(ci -> Map.of(
                "id", ci.getId(), "text", ci.getText(), "completed", ci.getCompleted()
        )).toList());
        return map;
    }
}
