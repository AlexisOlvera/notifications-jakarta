package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.domain.DeliveryStatus;
import org.eclipse.jakarta.notification.entity.DeliveryTask;

import java.net.InetAddress;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service for managing delivery tasks.
 */
@Stateless
public class DeliveryTaskService {

    private static final Logger LOG = Logger.getLogger(DeliveryTaskService.class.getName());
    private static final int MAX_ATTEMPTS = 5;

    @PersistenceContext(unitName = "notificationPU")
    private EntityManager em;

    private final String instanceId;

    public DeliveryTaskService() {
        String hostname;
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            hostname = "unknown";
        }
        this.instanceId = hostname + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Creates delivery tasks for all user/channel combinations.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void createTasks(UUID notificationId, Set<String> userIds, Set<Channel> channels) {
        int count = 0;
        for (String userId : userIds) {
            for (Channel channel : channels) {
                DeliveryTask task = new DeliveryTask();
                task.setNotificationId(notificationId);
                task.setUserId(userId);
                task.setChannel(channel);
                task.setStatus(DeliveryStatus.PENDING);
                task.setNextAttemptAt(Instant.now());

                em.persist(task);
                count++;
            }
        }

        final int finalCount = count;
        LOG.info(() -> String.format("Created %d delivery tasks for notification %s",
                finalCount, notificationId));
    }

    /**
     * Claims delivery tasks for a specific channel using SQL Server hints.
     * 
     * @param channel The channel to claim tasks for
     * @param limit   Maximum number of tasks to claim
     * @return List of claimed tasks
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public List<DeliveryTask> claimTasks(Channel channel, int limit) {
        Instant now = Instant.now();

        @SuppressWarnings("unchecked")
        List<UUID> taskIds = em.createNativeQuery(
                """
                        SELECT TOP (:limit) id
                        FROM delivery_task WITH (READPAST, UPDLOCK)
                        WHERE channel = :channel
                          AND status IN ('PENDING', 'PROCESSING')
                          AND next_attempt_at <= :now
                          AND attempt_count < :maxAttempts
                          AND (locked_by IS NULL OR locked_at < DATEADD(minute, -5, :now))
                        ORDER BY next_attempt_at ASC
                        """)
                .setParameter("limit", limit)
                .setParameter("channel", channel.name())
                .setParameter("now", now)
                .setParameter("maxAttempts", MAX_ATTEMPTS)
                .getResultList();

        if (taskIds.isEmpty()) {
            return List.of();
        }

        // Lock the tasks
        em.createQuery(
                """
                        UPDATE DeliveryTask t SET
                            t.status = :processing,
                            t.lockedBy = :instanceId,
                            t.lockedAt = :now,
                            t.attemptCount = t.attemptCount + 1
                        WHERE t.id IN :ids
                        """)
                .setParameter("processing", DeliveryStatus.PROCESSING)
                .setParameter("instanceId", instanceId)
                .setParameter("now", now)
                .setParameter("ids", taskIds)
                .executeUpdate();

        return em.createQuery(
                "SELECT t FROM DeliveryTask t WHERE t.id IN :ids", DeliveryTask.class)
                .setParameter("ids", taskIds)
                .getResultList();
    }

    /**
     * Marks a task as successfully sent.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void markSent(UUID taskId) {
        em.createQuery(
                """
                        UPDATE DeliveryTask t SET
                            t.status = :sent,
                            t.lockedBy = NULL,
                            t.lockedAt = NULL
                        WHERE t.id = :id
                        """)
                .setParameter("sent", DeliveryStatus.SENT)
                .setParameter("id", taskId)
                .executeUpdate();
    }

    /**
     * Marks a task as failed and schedules retry.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void markFailed(UUID taskId, String error) {
        DeliveryTask task = em.find(DeliveryTask.class, taskId);
        if (task == null) {
            return;
        }

        DeliveryStatus newStatus;
        Instant nextAttempt;

        if (task.getAttemptCount() >= MAX_ATTEMPTS) {
            newStatus = DeliveryStatus.DEAD;
            nextAttempt = null;
            LOG.log(Level.SEVERE, "Delivery task permanently failed: {0}", taskId);
        } else {
            newStatus = DeliveryStatus.PENDING;
            int delaySeconds = (int) Math.pow(2, task.getAttemptCount());
            nextAttempt = Instant.now().plusSeconds(delaySeconds);
        }

        em.createQuery(
                """
                        UPDATE DeliveryTask t SET
                            t.status = :status,
                            t.nextAttemptAt = :nextAttempt,
                            t.lastError = :error,
                            t.lockedBy = NULL,
                            t.lockedAt = NULL
                        WHERE t.id = :id
                        """)
                .setParameter("status", newStatus)
                .setParameter("nextAttempt", nextAttempt)
                .setParameter("error", error != null ? error.substring(0, Math.min(error.length(), 1000)) : null)
                .setParameter("id", taskId)
                .executeUpdate();
    }
}
