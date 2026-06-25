package com.taskboard.repository;

import com.taskboard.entity.Board;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BoardRepository extends JpaRepository<Board, String> {
    List<Board> findByWorkspaceIdOrderByCreatedAtDesc(String workspaceId);
}
