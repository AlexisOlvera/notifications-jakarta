package org.eclipse.jakarta.notification.entity;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * Materialized recipient - result of expanding audiences to individual users.
 */
@Entity
@Table(name = "notification_recipient", uniqueConstraints = @UniqueConstraint(columnNames = { "notification_id",
        "user_id" }))
public class NotificationRecipient {

    @Id
    @Column(name = "id", columnDefinition = "uniqueidentifier")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    public NotificationRecipient() {
    }

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Notification getNotification() {
        return notification;
    }

    public void setNotification(Notification notification) {
        this.notification = notification;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
