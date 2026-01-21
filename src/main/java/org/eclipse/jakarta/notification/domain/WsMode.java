package org.eclipse.jakarta.notification.domain;

/**
 * WebSocket display mode for notifications.
 */
public enum WsMode {
    /** No WebSocket delivery */
    NONE,
    /** Display as modal dialog */
    DIALOG,
    /** Display in inbox/notification center */
    INBOX
}
