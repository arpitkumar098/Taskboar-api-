package com.taskboard.repository;

import com.taskboard.entity.ChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, String> {
    @Query("SELECT COALESCE(MAX(ci.position), -1) FROM ChecklistItem ci WHERE ci.card.id = :cardId")
    Integer findMaxPositionByCardId(String cardId);
}
