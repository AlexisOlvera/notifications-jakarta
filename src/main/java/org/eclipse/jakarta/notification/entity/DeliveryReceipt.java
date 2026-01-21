package org.eclipse.jakarta.notification.entity;

import jakarta.persistence.*;
import org.eclipse.jakarta.notification.domain.Channel;

import java.time.Instant;
import java.util.UUID;

/**
 * Delivery receipt - tracks that a notification was delivered via a specific
 * channel.
 * Used for idempotency to prevent duplicate deliveries.
 */
@Entity
@Table(name = "delivery_receipt", uniqueConstraints = @UniqueConstraint(name = "uk_delivery_receipt", columnNames = {
        "notification_id", "user_id", "channel" }))
public class DeliveryReceipt {

    @Id
    @Column(name = "id", columnDefinition = "uniqueidentifier")
    private UUID id;

    @Column(name = "notification_id", nullable = false, columnDefinition = "uniqueidentifier")
    private UUID notificationId;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private Channel channel;

    @Column(name = "delivered_at", nullable = false)
    private Instant deliveredAt;

    public DeliveryReceipt() {
    }

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (deliveredAt == null) {
            deliveredAt = Instant.now();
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

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }
}
