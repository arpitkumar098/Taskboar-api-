package com.taskboard.repository;

import com.taskboard.entity.Activity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityRepository extends JpaRepository<Activity, String> {
    Page<Activity> findByBoardIdOrderByCreatedAtDesc(String boardId, Pageable pageable);
}
