package org.eclipse.jakarta.notification.entity;

import jakarta.persistence.*;
import org.eclipse.jakarta.notification.domain.AudienceType;

import java.util.UUID;

/**
 * Defines the target audience for a notification (group or individual user).
 */
@Entity
@Table(name = "notification_audience")
public class NotificationAudience {

    @Id
    @Column(name = "id", columnDefinition = "uniqueidentifier")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Enumerated(EnumType.STRING)
    @Column(name = "audience_type", nullable = false, length = 20)
    private AudienceType audienceType;

    @Column(name = "audience_value", nullable = false, length = 100)
    private String audienceValue;

    public NotificationAudience() {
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

    public AudienceType getAudienceType() {
        return audienceType;
    }

    public void setAudienceType(AudienceType audienceType) {
        this.audienceType = audienceType;
    }

    public String getAudienceValue() {
        return audienceValue;
    }

    public void setAudienceValue(String audienceValue) {
        this.audienceValue = audienceValue;
    }
}
