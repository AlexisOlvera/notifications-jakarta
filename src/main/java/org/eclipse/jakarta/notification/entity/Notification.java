package org.eclipse.jakarta.notification.entity;

import jakarta.persistence.*;
import org.eclipse.jakarta.notification.domain.WsMode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Main notification entity. Represents a notification to be sent to users.
 */
@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @Column(name = "id", columnDefinition = "uniqueidentifier")
    private UUID id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "body", nullable = false, length = 4000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "ws_mode", nullable = false, length = 20)
    private WsMode wsMode = WsMode.NONE;

    @Column(name = "ws_dialog_group_key", length = 100)
    private String wsDialogGroupKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "notification", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NotificationAudience> audiences = new ArrayList<>();

    @OneToMany(mappedBy = "notification", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NotificationRecipient> recipients = new ArrayList<>();

    @OneToMany(mappedBy = "notification", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NotificationChannel> channels = new ArrayList<>();

    public Notification() {
    }

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public WsMode getWsMode() {
        return wsMode;
    }

    public void setWsMode(WsMode wsMode) {
        this.wsMode = wsMode;
    }

    public String getWsDialogGroupKey() {
        return wsDialogGroupKey;
    }

    public void setWsDialogGroupKey(String wsDialogGroupKey) {
        this.wsDialogGroupKey = wsDialogGroupKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<NotificationAudience> getAudiences() {
        return audiences;
    }

    public void setAudiences(List<NotificationAudience> audiences) {
        this.audiences = audiences;
    }

    public List<NotificationRecipient> getRecipients() {
        return recipients;
    }

    public void setRecipients(List<NotificationRecipient> recipients) {
        this.recipients = recipients;
    }

    public List<NotificationChannel> getChannels() {
        return channels;
    }

    public void setChannels(List<NotificationChannel> channels) {
        this.channels = channels;
    }

    public void addAudience(NotificationAudience audience) {
        audiences.add(audience);
        audience.setNotification(this);
    }

    public void addRecipient(NotificationRecipient recipient) {
        recipients.add(recipient);
        recipient.setNotification(this);
    }

    public void addChannel(NotificationChannel channel) {
        channels.add(channel);
        channel.setNotification(this);
    }
}
