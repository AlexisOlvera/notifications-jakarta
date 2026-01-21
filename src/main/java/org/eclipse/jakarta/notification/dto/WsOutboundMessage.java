package org.eclipse.jakarta.notification.dto;

import lombok.Builder;

/**
 * Wrapper DTO for all outbound WebSocket messages.
 * type: "DIALOG_ITEM", "INBOX_ITEM", or "READ_CONFIRMED"
 */
@Builder
public record WsOutboundMessage(
        String type,
        Object payload) {
    public static final String TYPE_DIALOG_ITEM = "DIALOG_ITEM";
    public static final String TYPE_INBOX_ITEM = "INBOX_ITEM";
    public static final String TYPE_READ_CONFIRMED = "READ_CONFIRMED";

    public static WsOutboundMessage dialogItem(DialogItem item) {
        return new WsOutboundMessage(TYPE_DIALOG_ITEM, item);
    }

    public static WsOutboundMessage inboxItem(InboxItem item) {
        return new WsOutboundMessage(TYPE_INBOX_ITEM, item);
    }

    public static WsOutboundMessage readConfirmed(ReadConfirmed confirmed) {
        return new WsOutboundMessage(TYPE_READ_CONFIRMED, confirmed);
    }
}
