package com.taskboard.service;

import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.entity.*;
import com.taskboard.enums.Role;
import com.taskboard.exception.AppException;
import com.taskboard.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Board service — equivalent of Node.js board.service.js
 * Board CRUD, column management, activity feed, and audit logging.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class BoardService {

    private final BoardRepository boardRepository;
    private final ColumnRepository columnRepository;
    private final ActivityRepository activityRepository;
    private final WorkspaceService workspaceService;

    /**
     * Create board with 4 default columns.
     */
    @Transactional
    public Map<String, Object> create(ResourceRequest.CreateBoard request, String userId) {
        WorkspaceMember membership = workspaceService.checkMembership(request.getWorkspaceId(), userId);
        if (membership.getRole() == Role.VIEWER) {
            throw AppException.forbidden("Viewers cannot create boards");
        }

        Board board = Board.builder()
                .name(request.getName())
                .description(request.getDescription())
                .workspace(membership.getWorkspace())
                .build();
        boardRepository.save(board);

        // Create 4 default columns
        List<String> defaultNames = List.of("To Do", "In Progress", "Review", "Done");
        List<BoardColumn> columns = new ArrayList<>();
        for (int i = 0; i < defaultNames.size(); i++) {
            BoardColumn col = BoardColumn.builder()
                    .name(defaultNames.get(i))
                    .position(i)
                    .board(board)
                    .build();
            columnRepository.save(col);
            columns.add(col);
        }

        recordActivity(board, userId, "BOARD_CREATED", "board", board.getId(),
                Map.of("boardName", board.getName()));

        log.info("Board created: {} in workspace {}", request.getName(), request.getWorkspaceId());
        return boardToMap(board, columns);
    }

    /**
     * Get full board view (columns + cards, paginated).
     */
    public Map<String, Object> getById(String boardId, String userId, int cardPage, int cardLimit) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> AppException.notFound("Board not found"));
        verifyBoardAccess(board, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("id", board.getId());
        result.put("name", board.getName());
        result.put("description", board.getDescription());
        result.put("createdAt", board.getCreatedAt());
        result.put("workspace", Map.of("id", board.getWorkspace().getId(), "name", board.getWorkspace().getName()));

        // Columns with cards
        List<Map<String, Object>> columnList = board.getColumns().stream()
                .sorted(Comparator.comparingInt(BoardColumn::getPosition))
                .map(col -> {
                    Map<String, Object> colMap = new HashMap<>();
                    colMap.put("id", col.getId());
                    colMap.put("name", col.getName());
                    colMap.put("position", col.getPosition());
                    colMap.put("cards", col.getCards().stream()
                            .sorted(Comparator.comparingInt(Card::getPosition))
                            .map(this::cardSummaryMap)
                            .collect(Collectors.toList()));
                    return colMap;
                }).collect(Collectors.toList());
        result.put("columns", columnList);
        return result;
    }

    /**
     * List boards in a workspace.
     */
    public List<Map<String, Object>> getByWorkspace(String workspaceId, String userId) {
        workspaceService.checkMembership(workspaceId, userId);
        return boardRepository.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId).stream()
                .map(b -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", b.getId());
                    map.put("name", b.getName());
                    map.put("description", b.getDescription());
                    map.put("createdAt", b.getCreatedAt());
                    map.put("_count", Map.of("columns", b.getColumns().size()));
                    return map;
                }).collect(Collectors.toList());
    }

    /**
     * Delete a board (ADMIN only).
     */
    @Transactional
    public void delete(String boardId, String userId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> AppException.notFound("Board not found"));

        WorkspaceMember membership = workspaceService.checkMembership(
                board.getWorkspace().getId(), userId);
        if (membership.getRole() != Role.ADMIN) {
            throw AppException.forbidden("Only admins can delete boards");
        }

        boardRepository.delete(board);
        log.info("Board deleted: {}", boardId);
    }

    /**
     * Add a column to a board.
     */
    @Transactional
    public Map<String, Object> addColumn(String boardId, ResourceRequest.AddColumn request, String userId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> AppException.notFound("Board not found"));
        WorkspaceMember membership = verifyBoardAccess(board, userId);
        if (membership.getRole() == Role.VIEWER) {
            throw AppException.forbidden("Viewers cannot add columns");
        }

        Integer maxPosition = columnRepository.findMaxPositionByBoardId(boardId);
        BoardColumn column = BoardColumn.builder()
                .name(request.getName())
                .position(maxPosition + 1)
                .board(board)
                .build();
        columnRepository.save(column);

        recordActivity(board, userId, "COLUMN_CREATED", "column", column.getId(),
                Map.of("columnName", column.getName()));

        return Map.of("id", column.getId(), "name", column.getName(), "position", column.getPosition());
    }

    /**
     * Reorder columns (batch update positions).
     */
    @Transactional
    public void reorderColumns(String boardId, List<String> columnOrder, String userId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> AppException.notFound("Board not found"));
        verifyBoardAccess(board, userId);

        for (int i = 0; i < columnOrder.size(); i++) {
            BoardColumn col = columnRepository.findById(columnOrder.get(i))
                    .orElseThrow(() -> AppException.notFound("Column not found"));
            col.setPosition(i);
            columnRepository.save(col);
        }
    }

    /**
     * Get activity feed (paginated, most recent first).
     */
    public Map<String, Object> getActivity(String boardId, String userId, int page, int limit) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> AppException.notFound("Board not found"));
        verifyBoardAccess(board, userId);

        Page<Activity> activityPage = activityRepository.findByBoardIdOrderByCreatedAtDesc(
                boardId, PageRequest.of(page - 1, limit));

        List<Map<String, Object>> activities = activityPage.getContent().stream()
                .map(a -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", a.getId());
                    map.put("action", a.getAction());
                    map.put("entityType", a.getEntityType());
                    map.put("entityId", a.getEntityId());
                    map.put("metadata", a.getMetadata());
                    map.put("createdAt", a.getCreatedAt());
                    map.put("user", Map.of("id", a.getUser().getId(), "name", a.getUser().getName()));
                    return map;
                }).collect(Collectors.toList());

        return Map.of(
                "activities", activities,
                "page", activityPage.getNumber() + 1,
                "totalPages", activityPage.getTotalPages(),
                "total", activityPage.getTotalElements()
        );
    }

    // ==================== SHARED HELPERS ====================

    /**
     * Verify user has access to a board's workspace. Returns membership.
     * USED BY CardService.
     */
    public WorkspaceMember verifyBoardAccess(Board board, String userId) {
        return workspaceService.checkMembership(board.getWorkspace().getId(), userId);
    }

    /**
     * Record an activity entry in the audit log.
     * USED BY CardService for card activities.
     */
    public void recordActivity(Board board, String userId, String action,
                                String entityType, String entityId, Map<String, Object> metadata) {
        Activity activity = Activity.builder()
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .board(board)
                .user(User.builder().id(userId).build())
                .metadata(metadata)
                .build();
        activityRepository.save(activity);
    }

    private Map<String, Object> boardToMap(Board board, List<BoardColumn> columns) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", board.getId());
        map.put("name", board.getName());
        map.put("description", board.getDescription());
        map.put("columns", columns.stream().map(c -> Map.of(
                "id", c.getId(), "name", c.getName(), "position", c.getPosition()
        )).collect(Collectors.toList()));
        return map;
    }

    private Map<String, Object> cardSummaryMap(Card card) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", card.getId());
        map.put("title", card.getTitle());
        map.put("description", card.getDescription());
        map.put("position", card.getPosition());
        map.put("priority", card.getPriority().name());
        map.put("dueDate", card.getDueDate());
        map.put("assignees", card.getAssignees().stream().map(a -> Map.of(
                "user", Map.of("id", a.getUser().getId(), "name", a.getUser().getName())
        )).toList());
        map.put("_count", Map.of(
                "comments", card.getComments().size(),
                "checklist", card.getChecklist().size()
        ));
        return map;
    }
}
