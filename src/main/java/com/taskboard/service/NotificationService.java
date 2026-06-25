package com.taskboard.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Notification service — equivalent of Node.js queues/notification.queue.js
 *
 * Uses Spring @Async instead of BullMQ.
 * Methods return immediately; actual processing happens in a background thread.
 * In production, replace log.info with real email sending (SendGrid, AWS SES).
 */
@Service
@Slf4j
public class NotificationService {

    @Async
    public void sendTaskAssignedNotification(String email, String cardTitle, String assignerName) {
        log.info("📧 [NOTIFICATION] Task assigned: '{}' assigned to {} by {}",
                cardTitle, email, assignerName);
        // TODO: Replace with real email service (SendGrid, AWS SES)
        simulateEmailSend(email, "Task Assigned",
                "You've been assigned to: " + cardTitle + " by " + assignerName);
    }

    @Async
    public void sendCommentNotification(String email, String cardTitle, String commenterName) {
        log.info("📧 [NOTIFICATION] New comment on '{}' — notifying {}, comment by {}",
                cardTitle, email, commenterName);
        simulateEmailSend(email, "New Comment",
                commenterName + " commented on: " + cardTitle);
    }

    @Async
    public void sendDueSoonNotification(String email, String cardTitle) {
        log.info("📧 [NOTIFICATION] Task due soon: '{}' — notifying {}", cardTitle, email);
        simulateEmailSend(email, "Task Due Soon",
                "Your task '" + cardTitle + "' is due soon!");
    }

    @Async
    public void sendMemberAddedNotification(String email, String workspaceName, String addedBy) {
        log.info("📧 [NOTIFICATION] Member added to '{}' — notifying {}", workspaceName, email);
        simulateEmailSend(email, "Workspace Invitation",
                "You've been added to workspace: " + workspaceName + " by " + addedBy);
    }

    private void simulateEmailSend(String to, String subject, String body) {
        try {
            // Simulate network latency
            Thread.sleep(100);
            log.debug("Email sent to {} — Subject: {} — Body: {}", to, subject, body);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Notification interrupted: {}", e.getMessage());
        }
    }
}
