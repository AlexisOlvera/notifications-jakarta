package org.eclipse.jakarta.notification.domain;

/**
 * Status of a delivery task.
 */
public enum DeliveryStatus {
    /** Pending delivery */
    PENDING,
    /** Currently being processed */
    PROCESSING,
    /** Successfully sent */
    SENT,
    /** Failed permanently after max retries */
    DEAD
}
