package org.eclipse.jakarta.notification.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO for confirming read receipts to the client.
 */
@Builder
public record ReadConfirmed(
        List<UUID> notificationIds,
        Instant readAt) {
}
