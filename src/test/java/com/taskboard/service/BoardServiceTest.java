package com.taskboard.service;

import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.entity.*;
import com.taskboard.enums.Role;
import com.taskboard.exception.AppException;
import com.taskboard.repository.ActivityRepository;
import com.taskboard.repository.BoardRepository;
import com.taskboard.repository.ColumnRepository;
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
 * BoardService unit tests — 5 tests covering create, get, delete, add column.
 */
@ExtendWith(MockitoExtension.class)
class BoardServiceTest {

    @Mock private BoardRepository boardRepository;
    @Mock private ColumnRepository columnRepository;
    @Mock private ActivityRepository activityRepository;
    @Mock private WorkspaceService workspaceService;

    @InjectMocks private BoardService boardService;

    private User testUser;
    private Workspace testWorkspace;
    private WorkspaceMember adminMember;
    private WorkspaceMember viewerMember;
    private Board testBoard;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user-1").name("Arpit").email("arpit@test.com").password("hashed").build();

        testWorkspace = Workspace.builder()
                .id("ws-1").name("Test WS").owner(testUser)
                .boards(new ArrayList<>()).members(new ArrayList<>()).build();

        adminMember = WorkspaceMember.builder()
                .id("wm-1").workspace(testWorkspace).user(testUser).role(Role.ADMIN).build();

        viewerMember = WorkspaceMember.builder()
                .id("wm-v").workspace(testWorkspace).user(testUser).role(Role.VIEWER).build();

        testBoard = Board.builder()
                .id("board-1").name("Sprint 1").description("Week 1-2")
                .workspace(testWorkspace).columns(new ArrayList<>()).build();
    }

    @Nested
    @DisplayName("Create Board")
    class CreateTests {

        @Test
        @DisplayName("Should create board with 4 default columns")
        void create_success() {
            ResourceRequest.CreateBoard request = new ResourceRequest.CreateBoard();
            request.setName("Sprint 1");
            request.setDescription("Week 1");
            request.setWorkspaceId("ws-1");

            when(workspaceService.checkMembership("ws-1", "user-1")).thenReturn(adminMember);
            when(boardRepository.save(any(Board.class))).thenAnswer(inv -> {
                Board b = inv.getArgument(0);
                b.setId("new-board-id");
                return b;
            });
            when(columnRepository.save(any(BoardColumn.class))).thenAnswer(inv -> {
                BoardColumn c = inv.getArgument(0);
                c.setId("col-" + c.getName());
                return c;
            });
            when(activityRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Map<String, Object> result = boardService.create(request, "user-1");

            assertThat(result.get("name")).isEqualTo("Sprint 1");
            assertThat(result).containsKey("columns");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> cols = (List<Map<String, Object>>) result.get("columns");
            assertThat(cols).hasSize(4);
            assertThat(cols.get(0).get("name")).isEqualTo("To Do");
            assertThat(cols.get(3).get("name")).isEqualTo("Done");
            verify(columnRepository, times(4)).save(any(BoardColumn.class));
        }

        @Test
        @DisplayName("Should reject VIEWER from creating boards")
        void create_viewerForbidden() {
            ResourceRequest.CreateBoard request = new ResourceRequest.CreateBoard();
            request.setName("Blocked Board");
            request.setWorkspaceId("ws-1");

            when(workspaceService.checkMembership("ws-1", "user-1")).thenReturn(viewerMember);

            assertThatThrownBy(() -> boardService.create(request, "user-1"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("Viewers cannot create boards");
        }
    }

    @Nested
    @DisplayName("Delete Board")
    class DeleteTests {

        @Test
        @DisplayName("Should allow ADMIN to delete board")
        void delete_adminSuccess() {
            when(boardRepository.findById("board-1")).thenReturn(Optional.of(testBoard));
            when(workspaceService.checkMembership("ws-1", "user-1")).thenReturn(adminMember);

            boardService.delete("board-1", "user-1");

            verify(boardRepository).delete(testBoard);
        }

        @Test
        @DisplayName("Should reject non-ADMIN from deleting board")
        void delete_memberForbidden() {
            WorkspaceMember memberRole = WorkspaceMember.builder()
                    .id("wm-m").workspace(testWorkspace).user(testUser).role(Role.MEMBER).build();

            when(boardRepository.findById("board-1")).thenReturn(Optional.of(testBoard));
            when(workspaceService.checkMembership("ws-1", "user-1")).thenReturn(memberRole);

            assertThatThrownBy(() -> boardService.delete("board-1", "user-1"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("Only admins can delete");
        }
    }

    @Nested
    @DisplayName("Add Column")
    class AddColumnTests {

        @Test
        @DisplayName("Should add column with correct position")
        void addColumn_success() {
            ResourceRequest.AddColumn request = new ResourceRequest.AddColumn();
            request.setName("QA");

            when(boardRepository.findById("board-1")).thenReturn(Optional.of(testBoard));
            when(workspaceService.checkMembership("ws-1", "user-1")).thenReturn(adminMember);
            when(columnRepository.findMaxPositionByBoardId("board-1")).thenReturn(3);
            when(columnRepository.save(any(BoardColumn.class))).thenAnswer(inv -> {
                BoardColumn c = inv.getArgument(0);
                c.setId("col-qa");
                return c;
            });
            when(activityRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Map<String, Object> result = boardService.addColumn("board-1", request, "user-1");

            assertThat(result.get("name")).isEqualTo("QA");
            assertThat(result.get("position")).isEqualTo(4); // maxPosition + 1
        }
    }
}
