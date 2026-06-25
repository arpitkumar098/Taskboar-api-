package com.taskboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskboard.dto.request.AuthRequest;
import com.taskboard.dto.request.ResourceRequest;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full Workflow Integration Test — equivalent of Node.js tests/workflow.test.js
 *
 * Tests the COMPLETE user journey in sequence:
 * Register → Create Workspace → Create Board → Create Card
 * → Move Card → Add Comment → Check Activity Feed
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String EMAIL = "workflow_" + System.currentTimeMillis() + "@test.com";
    private static String token;
    private static String workspaceId;
    private static String boardId;
    private static String toDoColumnId;
    private static String inProgressColumnId;
    private static String cardId;

    @Test
    @Order(1)
    @DisplayName("Step 1: Register user")
    void registerUser() throws Exception {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail(EMAIL);
        request.setPassword("WorkflowTest123");
        request.setName("Workflow Tester");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        var data = extractData(result);
        token = (String) data.get("accessToken");
        Assertions.assertNotNull(token);
    }

    @Test
    @Order(2)
    @DisplayName("Step 2: Create workspace")
    void createWorkspace() throws Exception {
        ResourceRequest.CreateWorkspace request = new ResourceRequest.CreateWorkspace();
        request.setName("Test Workspace");
        request.setDescription("For testing");

        MvcResult result = mockMvc.perform(post("/api/v1/workspaces")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.workspace.name").value("Test Workspace"))
                .andReturn();

        var data = extractData(result);
        var workspace = (Map<?, ?>) data.get("workspace");
        workspaceId = (String) workspace.get("id");

        // Creator should be auto-added as ADMIN
        var members = (List<?>) workspace.get("members");
        Assertions.assertEquals(1, members.size());
    }

    @Test
    @Order(3)
    @DisplayName("Step 3: List user workspaces")
    void listWorkspaces() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.workspaces", hasSize(1)))
                .andExpect(jsonPath("$.data.workspaces[0].myRole").value("ADMIN"));
    }

    @Test
    @Order(4)
    @DisplayName("Step 4: Create board with default columns")
    void createBoard() throws Exception {
        ResourceRequest.CreateBoard request = new ResourceRequest.CreateBoard();
        request.setName("Sprint Board");
        request.setDescription("Sprint 1");
        request.setWorkspaceId(workspaceId);

        MvcResult result = mockMvc.perform(post("/api/v1/boards")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        var data = extractData(result);
        var board = (Map<?, ?>) data.get("board");
        boardId = (String) board.get("id");
        var columns = (List<Map<?, ?>>) board.get("columns");

        // Should have 4 default columns
        Assertions.assertEquals(4, columns.size());
        Assertions.assertEquals("To Do", columns.get(0).get("name"));
        Assertions.assertEquals("In Progress", columns.get(1).get("name"));

        toDoColumnId = (String) columns.get(0).get("id");
        inProgressColumnId = (String) columns.get(1).get("id");
    }

    @Test
    @Order(5)
    @DisplayName("Step 5: Create card in To Do column")
    void createCard() throws Exception {
        ResourceRequest.CreateCard request = new ResourceRequest.CreateCard();
        request.setTitle("Implement auth");
        request.setDescription("JWT with refresh tokens");
        request.setColumnId(toDoColumnId);
        request.setPriority(com.taskboard.enums.Priority.HIGH);

        MvcResult result = mockMvc.perform(post("/api/v1/cards")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.card.title").value("Implement auth"))
                .andExpect(jsonPath("$.data.card.priority").value("HIGH"))
                .andReturn();

        var data = extractData(result);
        var card = (Map<?, ?>) data.get("card");
        cardId = (String) card.get("id");
    }

    @Test
    @Order(6)
    @DisplayName("Step 6: Move card from To Do to In Progress")
    void moveCard() throws Exception {
        ResourceRequest.MoveCard request = new ResourceRequest.MoveCard();
        request.setTargetColumnId(inProgressColumnId);
        request.setTargetPosition(0);

        mockMvc.perform(put("/api/v1/cards/" + cardId + "/move")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Verify card is now in In Progress
        mockMvc.perform(get("/api/v1/cards/" + cardId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.card.column.name").value("In Progress"));
    }

    @Test
    @Order(7)
    @DisplayName("Step 7: Add comment to card")
    void addComment() throws Exception {
        ResourceRequest.AddComment request = new ResourceRequest.AddComment();
        request.setContent("Working on JWT rotation logic");

        mockMvc.perform(post("/api/v1/cards/" + cardId + "/comments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.comment.content").value("Working on JWT rotation logic"))
                .andExpect(jsonPath("$.data.comment.user.name").value("Workflow Tester"));
    }

    @Test
    @Order(8)
    @DisplayName("Step 8: Add checklist item")
    void addChecklistItem() throws Exception {
        ResourceRequest.AddChecklistItem request = new ResourceRequest.AddChecklistItem();
        request.setText("Write unit tests");

        mockMvc.perform(post("/api/v1/cards/" + cardId + "/checklist")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.item.text").value("Write unit tests"))
                .andExpect(jsonPath("$.data.item.completed").value(false));
    }

    @Test
    @Order(9)
    @DisplayName("Step 9: Activity feed shows all actions")
    void checkActivityFeed() throws Exception {
        mockMvc.perform(get("/api/v1/boards/" + boardId + "/activity")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activities[*].action",
                        hasItems("CARD_CREATED", "CARD_MOVED", "COMMENT_ADDED", "BOARD_CREATED")));
    }

    @Test
    @Order(10)
    @DisplayName("Step 10: Full board shows correct state")
    void verifyBoardState() throws Exception {
        mockMvc.perform(get("/api/v1/boards/" + boardId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.board.columns", hasSize(4)))
                // To Do should be empty (card was moved)
                .andExpect(jsonPath("$.data.board.columns[?(@.name=='To Do')].cards", hasSize(1)))
                // In Progress should have our card
                .andExpect(jsonPath("$.data.board.columns[?(@.name=='In Progress')].cards", hasSize(1)));
    }

    // ==================== HELPER ====================
    @SuppressWarnings("unchecked")
    private Map<String, Object> extractData(MvcResult result) throws Exception {
        String json = result.getResponse().getContentAsString();
        var responseMap = objectMapper.readValue(json, Map.class);
        return (Map<String, Object>) responseMap.get("data");
    }
}
