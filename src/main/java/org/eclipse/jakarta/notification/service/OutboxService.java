package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.eclipse.jakarta.notification.domain.OutboxStatus;
import org.eclipse.jakarta.notification.entity.OutboxEvent;

import java.net.InetAddress;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service for managing transactional outbox events.
 * Implements the Transactional Outbox pattern for reliable event processing.
 */
@Stateless
public class OutboxService {

    private static final Logger LOG = Logger.getLogger(OutboxService.class.getName());
    private static final int MAX_ATTEMPTS = 5;

    @PersistenceContext(unitName = "notificationPU")
    private EntityManager em;

    private final String instanceId;

    public OutboxService() {
        // Generate a unique instance ID for this server instance
        String hostname;
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            hostname = "unknown";
        }
        this.instanceId = hostname + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Creates a new outbox event for the given aggregate.
     * 
     * @param aggregateId The aggregate ID (e.g., notification ID)
     * @param eventType   The type of event (e.g., "NotificationCreated")
     * @return The created event ID
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public UUID createEvent(UUID aggregateId, String eventType) {
        OutboxEvent event = new OutboxEvent();
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setStatus(OutboxStatus.NEW);
        event.setNextAttemptAt(Instant.now());

        em.persist(event);
        em.flush();

        LOG.info(() -> String.format("Created outbox event: %s for aggregate: %s",
                event.getId(), aggregateId));
        return event.getId();
    }

    /**
     * Claims events for processing using SQL Server's READPAST and UPDLOCK hints.
     * This ensures cluster-safe claiming without double processing.
     * 
     * @param limit Maximum number of events to claim
     * @return List of claimed events
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public List<OutboxEvent> claimEvents(int limit) {
        Instant now = Instant.now();

        // Native query with SQL Server hints for cluster-safe claiming
        @SuppressWarnings("unchecked")
        List<UUID> eventIds = em.createNativeQuery(
                """
                        SELECT TOP (:limit) id
                        FROM outbox_event WITH (READPAST, UPDLOCK)
                        WHERE status IN ('NEW', 'PROCESSING')
                          AND next_attempt_at <= :now
                          AND attempt_count < :maxAttempts
                          AND (locked_by IS NULL OR locked_at < DATEADD(minute, -5, :now))
                        ORDER BY next_attempt_at ASC
                        """)
                .setParameter("limit", limit)
                .setParameter("now", now)
                .setParameter("maxAttempts", MAX_ATTEMPTS)
                .getResultList();

        if (eventIds.isEmpty()) {
            return List.of();
        }

        // Lock the events
        int updated = em.createQuery(
                """
                        UPDATE OutboxEvent e SET
                            e.status = :processing,
                            e.lockedBy = :instanceId,
                            e.lockedAt = :now,
                            e.attemptCount = e.attemptCount + 1
                        WHERE e.id IN :ids
                        """)
                .setParameter("processing", OutboxStatus.PROCESSING)
                .setParameter("instanceId", instanceId)
                .setParameter("now", now)
                .setParameter("ids", eventIds)
                .executeUpdate();

        LOG.info(() -> String.format("Claimed %d outbox events", updated));

        // Retrieve the locked events
        return em.createQuery(
                "SELECT e FROM OutboxEvent e WHERE e.id IN :ids", OutboxEvent.class)
                .setParameter("ids", eventIds)
                .getResultList();
    }

    /**
     * Marks an event as successfully processed.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void markDone(UUID eventId) {
        em.createQuery(
                """
                        UPDATE OutboxEvent e SET
                            e.status = :done,
                            e.lockedBy = NULL,
                            e.lockedAt = NULL
                        WHERE e.id = :id
                        """)
                .setParameter("done", OutboxStatus.DONE)
                .setParameter("id", eventId)
                .executeUpdate();

        LOG.info(() -> String.format("Marked outbox event as DONE: %s", eventId));
    }

    /**
     * Marks an event as failed and schedules retry.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void markFailed(UUID eventId, String error) {
        OutboxEvent event = em.find(OutboxEvent.class, eventId);
        if (event == null) {
            return;
        }

        OutboxStatus newStatus;
        Instant nextAttempt;

        if (event.getAttemptCount() >= MAX_ATTEMPTS) {
            newStatus = OutboxStatus.FAILED;
            nextAttempt = null;
            LOG.log(Level.SEVERE, "Outbox event permanently failed after {0} attempts: {1}",
                    new Object[] { MAX_ATTEMPTS, eventId });
        } else {
            newStatus = OutboxStatus.NEW;
            // Exponential backoff: 2^attempts seconds
            int delaySeconds = (int) Math.pow(2, event.getAttemptCount());
            nextAttempt = Instant.now().plusSeconds(delaySeconds);
            LOG.warning(() -> String.format("Outbox event failed, retry in %d seconds: %s",
                    delaySeconds, eventId));
        }

        em.createQuery(
                """
                        UPDATE OutboxEvent e SET
                            e.status = :status,
                            e.nextAttemptAt = :nextAttempt,
                            e.lockedBy = NULL,
                            e.lockedAt = NULL
                        WHERE e.id = :id
                        """)
                .setParameter("status", newStatus)
                .setParameter("nextAttempt", nextAttempt)
                .setParameter("id", eventId)
                .executeUpdate();
    }
}
