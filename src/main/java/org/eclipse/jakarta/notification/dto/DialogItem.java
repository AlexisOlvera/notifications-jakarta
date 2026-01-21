package org.eclipse.jakarta.notification.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for DIALOG type notifications sent via WebSocket.
 */
@Builder
public record DialogItem(
        UUID notificationId,
        String title,
        String body,
        Instant createdAt,
        String dialogGroupKey) {
}
