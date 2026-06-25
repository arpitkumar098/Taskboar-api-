package com.taskboard.repository;

import com.taskboard.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query("SELECT COUNT(w) FROM Workspace w WHERE w.owner.id = :userId")
    long countOwnedWorkspaces(String userId);

    @Query("SELECT COUNT(m) FROM WorkspaceMember m WHERE m.user.id = :userId")
    long countMemberships(String userId);
}
