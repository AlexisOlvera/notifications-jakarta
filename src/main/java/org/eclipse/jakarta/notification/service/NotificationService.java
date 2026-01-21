package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.dto.CreateNotificationRequest;
import org.eclipse.jakarta.notification.entity.*;

import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Core service for creating and managing notifications.
 */
@Stateless
public class NotificationService {

    private static final Logger LOG = Logger.getLogger(NotificationService.class.getName());

    @PersistenceContext(unitName = "notificationPU")
    private EntityManager em;

    @Inject
    private RecipientMaterializationService materializationService;

    @Inject
    private OutboxService outboxService;

    /**
     * Creates a new notification with the given details.
     * This method:
     * 1. Creates the notification entity
     * 2. Stores audiences
     * 3. Materializes recipients (expands groups to users)
     * 4. Stores channel selections
     * 5. Creates an outbox event for async processing
     * 
     * @param request The notification creation request
     * @return The created notification ID
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public UUID createNotification(CreateNotificationRequest request) {
        LOG.info(() -> String.format("Creating notification: %s", request.title()));

        // 1. Create notification entity
        Notification notification = new Notification();
        notification.setTitle(request.title());
        notification.setBody(request.body());
        notification.setWsMode(request.wsMode());
        notification.setWsDialogGroupKey(request.wsDialogGroupKey());

        // 2. Add audiences
        if (request.audiences() != null) {
            for (CreateNotificationRequest.AudienceEntry audienceEntry : request.audiences()) {
                NotificationAudience audience = new NotificationAudience();
                audience.setAudienceType(audienceEntry.type());
                audience.setAudienceValue(audienceEntry.value());
                notification.addAudience(audience);
            }
        }

        // 3. Materialize recipients
        Set<String> userIds = materializationService.materialize(
                request.audiences().stream()
                        .map(a -> new RecipientMaterializationService.AudienceEntry(a.type(), a.value()))
                        .toList());

        for (String userId : userIds) {
            NotificationRecipient recipient = new NotificationRecipient();
            recipient.setUserId(userId);
            notification.addRecipient(recipient);
        }

        // 4. Add channels
        if (request.channels() != null) {
            for (Channel channel : request.channels()) {
                NotificationChannel notifChannel = new NotificationChannel();
                notifChannel.setChannel(channel);
                notification.addChannel(notifChannel);
            }
        }

        // 5. Persist notification
        em.persist(notification);
        em.flush(); // Ensure ID is generated

        UUID notificationId = notification.getId();
        LOG.info(() -> String.format("Notification created with ID: %s, recipients: %d, channels: %d",
                notificationId, userIds.size(),
                request.channels() != null ? request.channels().size() : 0));

        // 6. Create outbox event for async processing
        outboxService.createEvent(notificationId, "NotificationCreated");

        return notificationId;
    }

    /**
     * Retrieves a notification by ID.
     */
    public Notification findById(UUID notificationId) {
        return em.find(Notification.class, notificationId);
    }

    /**
     * Retrieves all recipients for a notification.
     */
    public Set<String> getRecipientUserIds(UUID notificationId) {
        return em.createQuery(
                "SELECT r.userId FROM NotificationRecipient r WHERE r.notification.id = :notificationId",
                String.class)
                .setParameter("notificationId", notificationId)
                .getResultStream()
                .collect(Collectors.toSet());
    }

    /**
     * Retrieves all channels for a notification.
     */
    public Set<Channel> getChannels(UUID notificationId) {
        return em.createQuery(
                "SELECT c.channel FROM NotificationChannel c WHERE c.notification.id = :notificationId",
                Channel.class)
                .setParameter("notificationId", notificationId)
                .getResultStream()
                .collect(Collectors.toSet());
    }
}
