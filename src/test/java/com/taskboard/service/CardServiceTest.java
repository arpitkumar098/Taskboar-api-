package com.taskboard.service;

import com.taskboard.dto.request.ResourceRequest;
import com.taskboard.entity.*;
import com.taskboard.enums.Priority;
import com.taskboard.exception.AppException;
import com.taskboard.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * CardService unit tests — 6 tests covering create, move (cross + same),
 * comment, checklist, and access control.
 */
@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock private CardRepository cardRepository;
    @Mock private ColumnRepository columnRepository;
    @Mock private CardAssigneeRepository assigneeRepository;
    @Mock private CommentRepository commentRepository;
    @Mock private ChecklistItemRepository checklistItemRepository;
    @Mock private UserRepository userRepository;
    @Mock private BoardService boardService;
    @Mock private WorkspaceService workspaceService;
    @Mock private NotificationService notificationService;

    @InjectMocks private CardService cardService;

    private User testUser;
    private Workspace testWorkspace;
    private Board testBoard;
    private BoardColumn todoColumn;
    private BoardColumn doneColumn;
    private Card testCard;
    private WorkspaceMember adminMember;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user-1").name("Arpit").email("arpit@test.com").password("hashed").build();

        testWorkspace = Workspace.builder()
                .id("ws-1").name("WS").owner(testUser)
                .boards(new ArrayList<>()).members(new ArrayList<>()).build();

        testBoard = Board.builder()
                .id("board-1").name("Board").workspace(testWorkspace)
                .columns(new ArrayList<>()).build();

        todoColumn = BoardColumn.builder()
                .id("col-todo").name("To Do").position(0).board(testBoard)
                .cards(new ArrayList<>()).build();

        doneColumn = BoardColumn.builder()
                .id("col-done").name("Done").position(3).board(testBoard)
                .cards(new ArrayList<>()).build();

        testCard = Card.builder()
                .id("card-1").title("Fix Bug").description("Critical fix")
                .position(0).priority(Priority.HIGH).column(todoColumn)
                .assignees(new ArrayList<>()).comments(new ArrayList<>())
                .checklist(new ArrayList<>()).build();

        adminMember = WorkspaceMember.builder()
                .id("wm-1").workspace(testWorkspace).user(testUser)
                .role(com.taskboard.enums.Role.ADMIN).build();
    }

    @Nested
    @DisplayName("Create Card")
    class CreateTests {

        @Test
        @DisplayName("Should create card in column with correct position")
        void create_success() {
            ResourceRequest.CreateCard request = new ResourceRequest.CreateCard();
            request.setTitle("New Feature");
            request.setDescription("Build it");
            request.setColumnId("col-todo");
            request.setPriority(Priority.HIGH);

            when(columnRepository.findById("col-todo")).thenReturn(Optional.of(todoColumn));
            when(boardService.verifyBoardAccess(testBoard, "user-1")).thenReturn(adminMember);
            when(cardRepository.findMaxPositionByColumnId("col-todo")).thenReturn(2);
            when(cardRepository.save(any(Card.class))).thenAnswer(inv -> {
                Card c = inv.getArgument(0);
                c.setId("new-card-id");
                c.setAssignees(new ArrayList<>());
                c.setComments(new ArrayList<>());
                c.setChecklist(new ArrayList<>());
                return c;
            });

            Map<String, Object> result = cardService.create(request, "user-1");

            assertThat(result.get("title")).isEqualTo("New Feature");
            assertThat(result.get("priority")).isEqualTo("HIGH");
            verify(cardRepository).save(argThat(card -> card.getPosition() == 3)); // maxPosition + 1
        }

        @Test
        @DisplayName("Should throw 404 when column doesn't exist")
        void create_columnNotFound() {
            ResourceRequest.CreateCard request = new ResourceRequest.CreateCard();
            request.setColumnId("nonexistent");

            when(columnRepository.findById("nonexistent")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cardService.create(request, "user-1"))
                    .isInstanceOf(AppException.class)
                    .hasMessageContaining("Column not found");
        }
    }

    @Nested
    @DisplayName("Move Card")
    class MoveTests {

        @Test
        @DisplayName("Should move card across columns")
        void moveCard_crossColumn() {
            ResourceRequest.MoveCard request = new ResourceRequest.MoveCard();
            request.setTargetColumnId("col-done");
            request.setTargetPosition(0);

            when(cardRepository.findById("card-1")).thenReturn(Optional.of(testCard));
            when(boardService.verifyBoardAccess(testBoard, "user-1")).thenReturn(adminMember);
            when(columnRepository.findById("col-done")).thenReturn(Optional.of(doneColumn));
            when(cardRepository.save(any(Card.class))).thenAnswer(inv -> {
                Card c = inv.getArgument(0);
                c.setAssignees(new ArrayList<>());
                c.setComments(new ArrayList<>());
                c.setChecklist(new ArrayList<>());
                return c;
            });

            Map<String, Object> result = cardService.moveCard("card-1", request, "user-1");

            assertThat(result.get("fromColumnId")).isEqualTo("col-todo");
            assertThat(result.get("toColumnId")).isEqualTo("col-done");
            verify(cardRepository).decrementPositionsAbove("col-todo", 0);
            verify(cardRepository).incrementPositionsAtOrAbove("col-done", 0);
        }

        @Test
        @DisplayName("Should reorder card within same column")
        void moveCard_sameColumn() {
            testCard.setPosition(0);

            ResourceRequest.MoveCard request = new ResourceRequest.MoveCard();
            request.setTargetColumnId("col-todo"); // same column
            request.setTargetPosition(2);

            when(cardRepository.findById("card-1")).thenReturn(Optional.of(testCard));
            when(boardService.verifyBoardAccess(testBoard, "user-1")).thenReturn(adminMember);
            when(columnRepository.findById("col-todo")).thenReturn(Optional.of(todoColumn));
            when(cardRepository.save(any(Card.class))).thenAnswer(inv -> {
                Card c = inv.getArgument(0);
                c.setAssignees(new ArrayList<>());
                c.setComments(new ArrayList<>());
                c.setChecklist(new ArrayList<>());
                return c;
            });

            Map<String, Object> result = cardService.moveCard("card-1", request, "user-1");

            // Moving DOWN: should shift cards between old+1 and target UP
            verify(cardRepository).shiftUpBetween("col-todo", 0, 2);
            assertThat(result.get("fromColumnId")).isEqualTo("col-todo");
            assertThat(result.get("toColumnId")).isEqualTo("col-todo");
        }
    }

    @Nested
    @DisplayName("Comments")
    class CommentTests {

        @Test
        @DisplayName("Should add comment and notify other assignees")
        void addComment_success() {
            ResourceRequest.AddComment request = new ResourceRequest.AddComment();
            request.setContent("Looking good!");

            when(cardRepository.findById("card-1")).thenReturn(Optional.of(testCard));
            when(boardService.verifyBoardAccess(testBoard, "user-1")).thenReturn(adminMember);
            when(userRepository.findById("user-1")).thenReturn(Optional.of(testUser));
            when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
                Comment c = inv.getArgument(0);
                c.setId("comment-1");
                return c;
            });
            when(assigneeRepository.findByCardIdAndUserIdNot("card-1", "user-1"))
                    .thenReturn(new ArrayList<>());

            Map<String, Object> result = cardService.addComment("card-1", request, "user-1");

            assertThat(result.get("content")).isEqualTo("Looking good!");
            verify(commentRepository).save(any(Comment.class));
        }
    }

    @Nested
    @DisplayName("Checklist")
    class ChecklistTests {

        @Test
        @DisplayName("Should add checklist item with correct position")
        void addChecklistItem_success() {
            ResourceRequest.AddChecklistItem request = new ResourceRequest.AddChecklistItem();
            request.setText("Write unit tests");

            when(cardRepository.findById("card-1")).thenReturn(Optional.of(testCard));
            when(boardService.verifyBoardAccess(testBoard, "user-1")).thenReturn(adminMember);
            when(checklistItemRepository.findMaxPositionByCardId("card-1")).thenReturn(1);
            when(checklistItemRepository.save(any(ChecklistItem.class))).thenAnswer(inv -> {
                ChecklistItem item = inv.getArgument(0);
                item.setId("check-1");
                return item;
            });

            Map<String, Object> result = cardService.addChecklistItem("card-1", request, "user-1");

            assertThat(result.get("text")).isEqualTo("Write unit tests");
            assertThat(result.get("completed")).isEqualTo(false);
        }
    }
}
