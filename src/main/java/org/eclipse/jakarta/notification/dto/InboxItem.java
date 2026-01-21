package org.eclipse.jakarta.notification.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for INBOX type notifications sent via WebSocket.
 */
@Builder
public record InboxItem(
        UUID notificationId,
        String title,
        String body,
        Instant createdAt) {
}
