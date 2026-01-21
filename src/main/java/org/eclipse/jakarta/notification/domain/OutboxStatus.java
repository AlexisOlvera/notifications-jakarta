package org.eclipse.jakarta.notification.domain;

/**
 * Status of an outbox event in the transactional outbox pattern.
 */
public enum OutboxStatus {
    /** Newly created, pending processing */
    NEW,
    /** Currently being processed */
    PROCESSING,
    /** Successfully processed */
    DONE,
    /** Failed after max retries */
    FAILED
}
