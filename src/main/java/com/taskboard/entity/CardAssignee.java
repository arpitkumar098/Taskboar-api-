package com.taskboard.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * CardAssignee — join table between Card and User.
 * Composite unique prevents assigning same user twice.
 */
@Entity
@Table(name = "card_assignees",
    uniqueConstraints = @UniqueConstraint(columnNames = {"card_id", "user_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CardAssignee {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
