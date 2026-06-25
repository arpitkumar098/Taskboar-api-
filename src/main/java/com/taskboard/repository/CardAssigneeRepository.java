package com.taskboard.repository;

import com.taskboard.entity.CardAssignee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardAssigneeRepository extends JpaRepository<CardAssignee, String> {
    List<CardAssignee> findByCardIdAndUserIdNot(String cardId, String userId);
}
