package org.eclipse.jakarta.notification.entity;

import jakarta.persistence.*;
import org.eclipse.jakarta.notification.domain.ReadSource;

import java.time.Instant;
import java.util.UUID;

/**
 * Read receipt - tracks that a user has read a notification.
 * Only one read receipt per notification per user (not per session).
 */
@Entity
@Table(name = "read_receipt", uniqueConstraints = @UniqueConstraint(name = "uk_read_receipt", columnNames = {
        "notification_id", "user_id" }))
public class ReadReceipt {

    @Id
    @Column(name = "id", columnDefinition = "uniqueidentifier")
    private UUID id;

    @Column(name = "notification_id", nullable = false, columnDefinition = "uniqueidentifier")
    private UUID notificationId;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(name = "read_at", nullable = false)
    private Instant readAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "read_source", nullable = false, length = 30)
    private ReadSource readSource;

    public ReadReceipt() {
    }

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (readAt == null) {
            readAt = Instant.now();
        }
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(UUID notificationId) {
        this.notificationId = notificationId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public void setReadAt(Instant readAt) {
        this.readAt = readAt;
    }

    public ReadSource getReadSource() {
        return readSource;
    }

    public void setReadSource(ReadSource readSource) {
        this.readSource = readSource;
    }
}
