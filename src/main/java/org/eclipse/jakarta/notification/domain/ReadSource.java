package org.eclipse.jakarta.notification.domain;

/**
 * Source of read receipt - how the notification was marked as read.
 */
public enum ReadSource {
    /** User closed the dialog modal */
    DIALOG_CLOSED,
    /** User opened the inbox */
    INBOX_OPENED
}
