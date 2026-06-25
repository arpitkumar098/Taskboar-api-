package com.taskboard.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * CardLabel — join table between Card and Label.
 */
@Entity
@Table(name = "card_labels",
    uniqueConstraints = @UniqueConstraint(columnNames = {"card_id", "label_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CardLabel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "label_id", nullable = false)
    private Label label;
}
