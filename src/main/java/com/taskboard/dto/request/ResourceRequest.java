package com.taskboard.dto.request;

import com.taskboard.enums.Priority;
import com.taskboard.enums.Role;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * All workspace, board, and card request DTOs.
 */
public class ResourceRequest {

    // ==================== WORKSPACE ====================
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateWorkspace {
        @NotBlank @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
        private String name;
        @Size(max = 500)
        private String description;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class AddMember {
        @NotBlank @Email(message = "Valid email is required")
        private String email;
        private Role role; // Optional, defaults to MEMBER in service
    }

    // ==================== BOARD ====================
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateBoard {
        @NotBlank @Size(min = 1, max = 100, message = "Board name is required (max 100 chars)")
        private String name;
        @Size(max = 500)
        private String description;
        @NotBlank(message = "Workspace ID is required")
        private String workspaceId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class AddColumn {
        @NotBlank @Size(min = 1, max = 50, message = "Column name is required")
        private String name;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ReorderColumns {
        @NotNull(message = "columnOrder must be provided")
        private List<String> columnOrder;
    }

    // ==================== CARD ====================
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateCard {
        @NotBlank @Size(min = 1, max = 200, message = "Title is required (max 200 chars)")
        private String title;
        @Size(max = 5000)
        private String description;
        @NotBlank(message = "Column ID is required")
        private String columnId;
        private Priority priority;
        private LocalDateTime dueDate;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class UpdateCard {
        @Size(min = 1, max = 200)
        private String title;
        @Size(max = 5000)
        private String description;
        private Priority priority;
        private LocalDateTime dueDate;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class MoveCard {
        @NotBlank(message = "Target column ID is required")
        private String targetColumnId;
        @NotNull @Min(value = 0, message = "Target position is required")
        private Integer targetPosition;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class AssignUser {
        @NotBlank(message = "User ID is required")
        private String userId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class AddComment {
        @NotBlank @Size(min = 1, max = 2000, message = "Comment content is required")
        private String content;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class AddChecklistItem {
        @NotBlank @Size(min = 1, max = 500, message = "Checklist item text is required")
        private String text;
    }
}
