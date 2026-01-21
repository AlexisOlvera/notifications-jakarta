package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.entity.DeliveryReceipt;

import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service for managing delivery receipts (idempotency).
 */
@Stateless
public class DeliveryReceiptService {

    private static final Logger LOG = Logger.getLogger(DeliveryReceiptService.class.getName());

    @PersistenceContext(unitName = "notificationPU")
    private EntityManager em;

    /**
     * Records a delivery receipt. Idempotent - ignores duplicates.
     * 
     * @param notificationId The notification ID
     * @param userId         The user ID
     * @param channel        The delivery channel
     * @return true if a new receipt was created, false if it already existed
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public boolean recordDelivery(UUID notificationId, String userId, Channel channel) {
        // Check if receipt already exists (idempotency)
        Long existingCount = em.createQuery(
                "SELECT COUNT(r) FROM DeliveryReceipt r " +
                        "WHERE r.notificationId = :notifId AND r.userId = :userId AND r.channel = :channel",
                Long.class)
                .setParameter("notifId", notificationId)
                .setParameter("userId", userId)
                .setParameter("channel", channel)
                .getSingleResult();

        if (existingCount > 0) {
            LOG.fine(() -> String.format("Delivery receipt already exists for notification=%s, user=%s, channel=%s",
                    notificationId, userId, channel));
            return false;
        }

        // Create new receipt
        DeliveryReceipt receipt = new DeliveryReceipt();
        receipt.setNotificationId(notificationId);
        receipt.setUserId(userId);
        receipt.setChannel(channel);
        receipt.setDeliveredAt(Instant.now());

        em.persist(receipt);

        LOG.info(() -> String.format("Recorded delivery receipt for notification=%s, user=%s, channel=%s",
                notificationId, userId, channel));
        return true;
    }

    /**
     * Checks if a delivery receipt exists.
     */
    public boolean hasDeliveryReceipt(UUID notificationId, String userId, Channel channel) {
        Long count = em.createQuery(
                "SELECT COUNT(r) FROM DeliveryReceipt r " +
                        "WHERE r.notificationId = :notifId AND r.userId = :userId AND r.channel = :channel",
                Long.class)
                .setParameter("notifId", notificationId)
                .setParameter("userId", userId)
                .setParameter("channel", channel)
                .getSingleResult();

        return count > 0;
    }
}
