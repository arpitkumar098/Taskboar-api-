package com.taskboard.repository;

import com.taskboard.entity.BoardColumn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ColumnRepository extends JpaRepository<BoardColumn, String> {
    @Query("SELECT COALESCE(MAX(c.position), -1) FROM BoardColumn c WHERE c.board.id = :boardId")
    Integer findMaxPositionByBoardId(String boardId);
}
