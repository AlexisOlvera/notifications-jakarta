package org.eclipse.jakarta.notification.dto;

import lombok.Builder;

import java.util.List;
import java.util.UUID;

/**
 * DTO for messages received from WebSocket clients.
 * type: "ACK_DIALOG_CLOSED" or "ACK_INBOX_OPENED"
 */
@Builder
public record WsClientMessage(
        String type,
        List<UUID> notificationIds) {
    public static final String ACK_DIALOG_CLOSED = "ACK_DIALOG_CLOSED";
    public static final String ACK_INBOX_OPENED = "ACK_INBOX_OPENED";
}
