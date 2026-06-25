package com.taskboard.service;

import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.entity.User;
import com.taskboard.entity.Workspace;
import com.taskboard.entity.WorkspaceMember;
import com.taskboard.enums.Role;
import com.taskboard.exception.AppException;
import com.taskboard.repository.UserRepository;
import com.taskboard.repository.WorkspaceMemberRepository;
import com.taskboard.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Workspace service — equivalent of Node.js workspace.service.js
 * Handles workspace CRUD, member management, and access control.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository memberRepository;
    private final UserRepository userRepository;

    /**
     * Create a workspace. Creator is auto-added as ADMIN.
     */
    @Transactional
    public Map<String, Object> create(ResourceRequest.CreateWorkspace request, String ownerId) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> AppException.notFound("User not found"));

        Workspace workspace = Workspace.builder()
                .name(request.getName())
                .description(request.getDescription())
                .owner(owner)
                .build();
        workspaceRepository.save(workspace);

        // Auto-add creator as ADMIN
        WorkspaceMember member = WorkspaceMember.builder()
                .workspace(workspace)
                .user(owner)
                .role(Role.ADMIN)
                .build();
        memberRepository.save(member);

        log.info("Workspace created: {} by user {}", request.getName(), ownerId);
        return workspaceToMap(workspace, List.of(member));
    }

    /**
     * Get all workspaces the user belongs to.
     */
    public List<Map<String, Object>> getUserWorkspaces(String userId) {
        List<WorkspaceMember> memberships = memberRepository.findByUserIdOrderByJoinedAtDesc(userId);
        return memberships.stream().map(m -> {
            Map<String, Object> ws = new HashMap<>();
            Workspace w = m.getWorkspace();
            ws.put("id", w.getId());
            ws.put("name", w.getName());
            ws.put("description", w.getDescription());
            ws.put("createdAt", w.getCreatedAt());
            ws.put("myRole", m.getRole().name());
            ws.put("_count", Map.of(
                    "boards", w.getBoards().size(),
                    "members", w.getMembers().size()));
            return ws;
        }).collect(Collectors.toList());
    }

    /**
     * Get workspace by ID (with membership check).
     */
    public Map<String, Object> getById(String workspaceId, String userId) {
        WorkspaceMember membership = checkMembership(workspaceId, userId);
        Workspace workspace = membership.getWorkspace();

        Map<String, Object> result = workspaceToMap(workspace, workspace.getMembers());
        result.put("myRole", membership.getRole().name());
        return result;
    }

    /**
     * Add a member to workspace (ADMIN only).
     */
    @Transactional
    public Map<String, Object> addMember(String workspaceId, ResourceRequest.AddMember request, String requesterId) {
        WorkspaceMember requester = checkMembership(workspaceId, requesterId);
        if (requester.getRole() != Role.ADMIN) {
            throw AppException.forbidden("Only admins can add members");
        }

        User userToAdd = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> AppException.notFound("User not found with this email"));

        if (memberRepository.existsByWorkspaceIdAndUserId(workspaceId, userToAdd.getId())) {
            throw AppException.conflict("User is already a member of this workspace");
        }

        Role role = request.getRole() != null ? request.getRole() : Role.MEMBER;
        WorkspaceMember member = WorkspaceMember.builder()
                .workspace(requester.getWorkspace())
                .user(userToAdd)
                .role(role)
                .build();
        memberRepository.save(member);

        log.info("Member added to workspace {}: {} as {}", workspaceId, request.getEmail(), role);
        return Map.of("id", member.getId(), "role", member.getRole().name(),
                "user", Map.of("id", userToAdd.getId(), "name", userToAdd.getName(), "email", userToAdd.getEmail()));
    }

    /**
     * Update workspace (ADMIN only).
     */
    @Transactional
    public Map<String, Object> update(String workspaceId, ResourceRequest.CreateWorkspace request, String requesterId) {
        WorkspaceMember membership = checkMembership(workspaceId, requesterId);
        if (membership.getRole() != Role.ADMIN) {
            throw AppException.forbidden("Only admins can update workspace");
        }

        Workspace workspace = membership.getWorkspace();
        workspace.setName(request.getName());
        workspace.setDescription(request.getDescription());
        workspaceRepository.save(workspace);

        return Map.of("id", workspace.getId(), "name", workspace.getName(),
                "description", workspace.getDescription() != null ? workspace.getDescription() : "");
    }

    /**
     * Delete workspace (owner only).
     */
    @Transactional
    public void delete(String workspaceId, String requesterId) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> AppException.notFound("Workspace not found"));

        if (!workspace.getOwner().getId().equals(requesterId)) {
            throw AppException.forbidden("Only the workspace owner can delete it");
        }

        if (workspace.getBoards().size() > 10) {
            log.warn("Large workspace deletion: {} has {} boards", workspaceId, workspace.getBoards().size());
        }

        workspaceRepository.delete(workspace);
        log.info("Workspace deleted: {}", workspaceId);
    }

    // ==================== SHARED HELPER ====================

    /**
     * Check if a user is a member of a workspace. Throws 403 if not.
     * USED BY BoardService AND CardService for access control.
     */
    public WorkspaceMember checkMembership(String workspaceId, String userId) {
        return memberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> AppException.forbidden("You are not a member of this workspace"));
    }

    private Map<String, Object> workspaceToMap(Workspace w, List<WorkspaceMember> members) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", w.getId());
        map.put("name", w.getName());
        map.put("description", w.getDescription());
        map.put("createdAt", w.getCreatedAt());
        map.put("members", members.stream().map(m -> Map.of(
                "id", m.getId(), "role", m.getRole().name(),
                "user", Map.of("id", m.getUser().getId(), "name", m.getUser().getName(), "email", m.getUser().getEmail())
        )).toList());
        map.put("_count", Map.of("boards", w.getBoards().size(), "members", members.size()));
        return map;
    }
}
