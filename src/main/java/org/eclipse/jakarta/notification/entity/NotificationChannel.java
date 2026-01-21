package org.eclipse.jakarta.notification.entity;

import jakarta.persistence.*;
import org.eclipse.jakarta.notification.domain.Channel;

import java.util.UUID;

/**
 * Persists the selected channels for a notification.
 */
@Entity
@Table(name = "notification_channel", uniqueConstraints = @UniqueConstraint(columnNames = { "notification_id",
        "channel" }))
public class NotificationChannel {

    @Id
    @Column(name = "id", columnDefinition = "uniqueidentifier")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private Channel channel;

    public NotificationChannel() {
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

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }
}
