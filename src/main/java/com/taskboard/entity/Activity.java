package com.taskboard.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Activity entity — audit log for board actions.
 * Tracks who did what, when, and on which entity.
 */
@Entity
@Table(name = "activities", indexes = {
    @Index(name = "idx_activity_board_created", columnList = "board_id, createdAt")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String action; // CARD_CREATED, CARD_MOVED, MEMBER_ADDED, etc.

    @Column(nullable = false)
    private String entityType; // card, column, board, workspace

    @Column(nullable = false)
    private String entityId;

    @CreationTimestamp
    private LocalDateTime createdAt;

    // Native JSON for structured audit data
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    // ==================== RELATIONS ====================
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "board_id", nullable = false)
    private Board board;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
