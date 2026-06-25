package com.taskboard.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Public-facing WebSocket event emitter.
 * Controllers use this to broadcast real-time events to board subscribers.
 *
 * Pattern: REST mutation → success → emitBoardEvent → STOMP broadcast
 *
 * Equivalent of emitBoardEvent() from Node.js socket/index.js
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BoardWebSocketHandler {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Broadcast an event to all clients subscribed to /topic/board/{boardId}.
     *
     * @param boardId The board to broadcast to
     * @param event   The event name (e.g., "card:moved", "board:created")
     * @param data    The event payload
     */
    public void emitBoardEvent(String boardId, String event, Map<String, Object> data) {
        try {
            Map<String, Object> payload = Map.of("event", event, "data", data);
            messagingTemplate.convertAndSend("/topic/board/" + boardId, payload);
            log.debug("📡 WebSocket [{}] → board:{}", event, boardId);
        } catch (Exception e) {
            // Graceful degradation — don't crash API if WebSocket fails
            log.warn("WebSocket emit failed: {}", e.getMessage());
        }
    }
}
