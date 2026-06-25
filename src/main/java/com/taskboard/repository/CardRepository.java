package com.taskboard.repository;

import com.taskboard.entity.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CardRepository extends JpaRepository<Card, String> {

    @Query("SELECT COALESCE(MAX(c.position), -1) FROM Card c WHERE c.column.id = :columnId")
    Integer findMaxPositionByColumnId(String columnId);

    // Card move: close gap in source column
    @Modifying
    @Query("UPDATE Card c SET c.position = c.position - 1 WHERE c.column.id = :columnId AND c.position > :position")
    void decrementPositionsAbove(String columnId, int position);

    // Card move: make space in target column
    @Modifying
    @Query("UPDATE Card c SET c.position = c.position + 1 WHERE c.column.id = :columnId AND c.position >= :position")
    void incrementPositionsAtOrAbove(String columnId, int position);

    // Card move: reorder within same column (moving down)
    @Modifying
    @Query("UPDATE Card c SET c.position = c.position - 1 WHERE c.column.id = :columnId AND c.position > :fromPos AND c.position <= :toPos")
    void shiftUpBetween(String columnId, int fromPos, int toPos);

    // Card move: reorder within same column (moving up)
    @Modifying
    @Query("UPDATE Card c SET c.position = c.position + 1 WHERE c.column.id = :columnId AND c.position >= :toPos AND c.position < :fromPos")
    void shiftDownBetween(String columnId, int toPos, int fromPos);
}
