package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.eclipse.jakarta.notification.domain.ReadSource;
import org.eclipse.jakarta.notification.dto.ReadConfirmed;
import org.eclipse.jakarta.notification.dto.WsOutboundMessage;
import org.eclipse.jakarta.notification.entity.ReadReceipt;
import org.eclipse.jakarta.notification.websocket.SessionRegistry;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service for managing read receipts.
 */
@Stateless
public class ReadReceiptService {

    private static final Logger LOG = Logger.getLogger(ReadReceiptService.class.getName());

    @PersistenceContext(unitName = "notificationPU")
    private EntityManager em;

    @Inject
    private SessionRegistry sessionRegistry;

    /**
     * Marks notifications as read and broadcasts to all user sessions.
     * 
     * @param userId          The user ID
     * @param notificationIds The notification IDs to mark as read
     * @param source          The source of the read action (DIALOG_CLOSED or
     *                        INBOX_OPENED)
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void markReadAndBroadcast(String userId, List<UUID> notificationIds, ReadSource source) {
        if (notificationIds == null || notificationIds.isEmpty()) {
            return;
        }

        Instant readAt = Instant.now();
        List<UUID> newlyMarkedIds = new ArrayList<>();

        for (UUID notificationId : notificationIds) {
            boolean created = markRead(notificationId, userId, readAt, source);
            if (created) {
                newlyMarkedIds.add(notificationId);
            }
        }

        if (!newlyMarkedIds.isEmpty()) {
            LOG.info(() -> String.format("Marked %d notifications as read for user %s",
                    newlyMarkedIds.size(), userId));

            // Broadcast to all sessions of the user
            ReadConfirmed confirmed = ReadConfirmed.builder()
                    .notificationIds(newlyMarkedIds)
                    .readAt(readAt)
                    .build();

            WsOutboundMessage message = WsOutboundMessage.readConfirmed(confirmed);
            sessionRegistry.sendToUser(userId, message);
        }
    }

    /**
     * Marks a single notification as read. Idempotent.
     * 
     * @return true if a new receipt was created, false if it already existed
     */
    private boolean markRead(UUID notificationId, String userId, Instant readAt, ReadSource source) {
        // Check if already read (idempotency)
        Long existingCount = em.createQuery(
                "SELECT COUNT(r) FROM ReadReceipt r " +
                        "WHERE r.notificationId = :notifId AND r.userId = :userId",
                Long.class)
                .setParameter("notifId", notificationId)
                .setParameter("userId", userId)
                .getSingleResult();

        if (existingCount > 0) {
            return false;
        }

        // Create new receipt
        ReadReceipt receipt = new ReadReceipt();
        receipt.setNotificationId(notificationId);
        receipt.setUserId(userId);
        receipt.setReadAt(readAt);
        receipt.setReadSource(source);

        em.persist(receipt);
        return true;
    }

    /**
     * Checks if a notification has been read by a user.
     */
    public boolean isRead(UUID notificationId, String userId) {
        Long count = em.createQuery(
                "SELECT COUNT(r) FROM ReadReceipt r " +
                        "WHERE r.notificationId = :notifId AND r.userId = :userId",
                Long.class)
                .setParameter("notifId", notificationId)
                .setParameter("userId", userId)
                .getSingleResult();

        return count > 0;
    }

    /**
     * Gets all unread notification IDs for a user.
     */
    public List<UUID> getUnreadNotificationIds(String userId) {
        return em.createQuery(
                """
                        SELECT nr.notification.id FROM NotificationRecipient nr
                        WHERE nr.userId = :userId
                          AND NOT EXISTS (
                              SELECT 1 FROM ReadReceipt rr
                              WHERE rr.notificationId = nr.notification.id
                                AND rr.userId = :userId
                          )
                        """, UUID.class)
                .setParameter("userId", userId)
                .getResultList();
    }
}
