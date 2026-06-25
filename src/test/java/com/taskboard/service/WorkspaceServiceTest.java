package com.taskboard.service;

import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.entity.Board;
import com.taskboard.entity.User;
import com.taskboard.entity.Workspace;
import com.taskboard.entity.WorkspaceMember;
import com.taskboard.enums.Role;
import com.taskboard.exception.AppException;
import com.taskboard.repository.UserRepository;
import com.taskboard.repository.WorkspaceMemberRepository;
import com.taskboard.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * WorkspaceService unit tests — 6 tests covering CRUD, membership, and RBAC.
 */
@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock private WorkspaceRepository workspaceRepository;
    @Mock private WorkspaceMemberRepository memberRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private WorkspaceService workspaceService;

    private User testUser;
    private Workspace testWorkspace;
    private WorkspaceMember adminMember;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user-1")
                .email("arpit@test.com")
                .name("Arpit")
                .password("hashed")
                .build();

        testWorkspace = Workspace.builder()
                .id("ws-1")
                .name("Test Workspace")
                .description("A test workspace")
                .owner(testUser)
                .boards(new ArrayList<>())
                .members(new ArrayList<>())
                .build();

        adminMember = WorkspaceMember.builder()
                .id("wm-1")
                .workspace(testWorkspace)
                .user(testUser)
                .role(Role.ADMIN)
                .build();

        testWorkspace.getMembers().add(adminMember);
    }

    @Nested
    @DisplayName("Create Workspace")
    class CreateTests {

        @Test
        @DisplayName("Should create workspace and add creator as ADMIN")
        void create_success() {
            ResourceRequest.CreateWorkspace request = new ResourceRequest.CreateWorkspace();
            request.setName("My Project");
            request.setDescription("Cool project");

            when(userRepository.findById("user-1")).thenReturn(Optional.of(testUser));
            when(workspaceRepository.save(any(Workspace.class))).thenAnswer(inv -> {
                Workspace ws = inv.getArgument(0);
                ws.setId("new-ws-id");
                ws.setBoards(new ArrayList<>());
                ws.setMembers(new ArrayList<>());
                return ws;
            });
            when(memberRepository.save(any(WorkspaceMember.class))).thenAnswer(inv -> {
                WorkspaceMember m = inv.getArgument(0);
                m.setId("new-wm-id");
                return m;
            });

            Map<String, Object> result = workspaceService.create(request, "user-1");

            assertThat(result).containsKey("id");
            assertThat(result).containsKey("name");
            assertThat(result.get("name")).isEqualTo("My Project");
            verify(workspaceRepository).save(any(Workspace.class));
            verify(memberRepository).save(argThat(m -> m.getRole() == Role.ADMIN));
        }
    }

    @Nested
    @DisplayName("Get Workspaces")
    class GetTests {

        @Test
        @DisplayName("Should return user's workspaces with counts")
        void getUserWorkspaces_success() {
            when(memberRepository.findByUserIdOrderByJoinedAtDesc("user-1"))
                    .thenReturn(List.of(adminMember));

            List<Map<String, Object>> result = workspaceService.getUserWorkspaces("user-1");

            assertThat(result).hasSize(1);
            assertThat(result.get(0).get("name")).isEqualTo("Test Workspace");
            assertThat(result.get(0).get("myRole")).isEqualTo("ADMIN");
            assertThat(result.get(0)).containsKey("_count");
        }

        @Test
        @DisplayName("Should return workspace details with membership check")
        void getById_success() {
            when(memberRepository.findByWorkspaceIdAndUserId("ws-1", "user-1"))
                    .thenReturn(Optional.of(adminMember));

            Map<String, Object> result = workspaceService.getById("ws-1", "user-1");

            assertThat(result.get("id")).isEqualTo("ws-1");
            assertThat(result.get("myRole")).isEqualTo("ADMIN");
        }

        @Test
        @DisplayName("Should throw 403 when user is not a member")
        void getById_notMember() {
            when(memberRepository.findByWorkspaceIdAndUserId("ws-1", "stranger-id"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> workspaceService.getById("ws-1", "stranger-id"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("not a member");
        }
    }

    @Nested
    @DisplayName("Add Member")
    class AddMemberTests {

        @Test
        @DisplayName("Should add member when requester is ADMIN")
        void addMember_success() {
            User newUser = User.builder()
                    .id("user-2")
                    .email("dev@test.com")
                    .name("Dev")
                    .build();

            ResourceRequest.AddMember request = new ResourceRequest.AddMember();
            request.setEmail("dev@test.com");
            request.setRole(Role.MEMBER);

            when(memberRepository.findByWorkspaceIdAndUserId("ws-1", "user-1"))
                    .thenReturn(Optional.of(adminMember));
            when(userRepository.findByEmail("dev@test.com")).thenReturn(Optional.of(newUser));
            when(memberRepository.existsByWorkspaceIdAndUserId("ws-1", "user-2")).thenReturn(false);
            when(memberRepository.save(any(WorkspaceMember.class))).thenAnswer(inv -> {
                WorkspaceMember m = inv.getArgument(0);
                m.setId("wm-2");
                return m;
            });

            Map<String, Object> result = workspaceService.addMember("ws-1", request, "user-1");

            assertThat(result.get("role")).isEqualTo("MEMBER");
            verify(memberRepository).save(any(WorkspaceMember.class));
        }

        @Test
        @DisplayName("Should reject non-admin trying to add members")
        void addMember_notAdmin() {
            WorkspaceMember viewerMember = WorkspaceMember.builder()
                    .id("wm-v")
                    .workspace(testWorkspace)
                    .user(testUser)
                    .role(Role.VIEWER)
                    .build();

            ResourceRequest.AddMember request = new ResourceRequest.AddMember();
            request.setEmail("dev@test.com");

            when(memberRepository.findByWorkspaceIdAndUserId("ws-1", "user-1"))
                    .thenReturn(Optional.of(viewerMember));

            assertThatThrownBy(() -> workspaceService.addMember("ws-1", request, "user-1"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("Only admins");
        }
    }

    @Nested
    @DisplayName("Delete Workspace")
    class DeleteTests {

        @Test
        @DisplayName("Should allow owner to delete workspace")
        void delete_ownerSuccess() {
            when(workspaceRepository.findById("ws-1")).thenReturn(Optional.of(testWorkspace));

            workspaceService.delete("ws-1", "user-1");

            verify(workspaceRepository).delete(testWorkspace);
        }

        @Test
        @DisplayName("Should reject non-owner from deleting workspace")
        void delete_notOwner() {
            when(workspaceRepository.findById("ws-1")).thenReturn(Optional.of(testWorkspace));

            assertThatThrownBy(() -> workspaceService.delete("ws-1", "other-user-id"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("owner");
        }
    }
}
