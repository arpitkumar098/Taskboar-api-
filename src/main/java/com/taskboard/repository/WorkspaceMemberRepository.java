package com.taskboard.repository;

import com.taskboard.entity.WorkspaceMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, String> {
    Optional<WorkspaceMember> findByWorkspaceIdAndUserId(String workspaceId, String userId);
    List<WorkspaceMember> findByUserIdOrderByJoinedAtDesc(String userId);
    boolean existsByWorkspaceIdAndUserId(String workspaceId, String userId);
}
