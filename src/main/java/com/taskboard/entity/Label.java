package com.taskboard.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Label entity — reusable colored tags for cards.
 */
@Entity
@Table(name = "labels")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Label {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String color; // Hex color code
}
