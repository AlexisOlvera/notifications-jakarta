package org.eclipse.jakarta.notification.dto;

import lombok.Builder;
import org.eclipse.jakarta.notification.domain.AudienceType;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.domain.WsMode;

import java.util.List;

/**
 * Request DTO for creating a new notification.
 */
@Builder
public record CreateNotificationRequest(
        String title,
        String body,
        WsMode wsMode,
        String wsDialogGroupKey,
        List<AudienceEntry> audiences,
        List<Channel> channels) {
    @Builder
    public record AudienceEntry(
            AudienceType type,
            String value) {
    }
}
