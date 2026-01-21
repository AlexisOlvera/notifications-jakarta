package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import org.eclipse.jakarta.notification.entity.OutboxEvent;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Scheduled processor for outbox events.
 * Runs periodically to process pending events and create delivery tasks.
 */
@Singleton
@Startup
public class OutboxProcessor {

    private static final Logger LOG = Logger.getLogger(OutboxProcessor.class.getName());
    private static final int BATCH_SIZE = 10;

    @Inject
    private OutboxService outboxService;

    @Inject
    private DeliveryTaskService deliveryTaskService;

    @Inject
    private NotificationService notificationService;

    /**
     * Processes outbox events every 5 seconds.
     */
    @Schedule(second = "*/5", minute = "*", hour = "*", persistent = false)
    public void processOutboxEvents() {
        try {
            List<OutboxEvent> events = outboxService.claimEvents(BATCH_SIZE);

            for (OutboxEvent event : events) {
                processEvent(event);
            }

            if (!events.isEmpty()) {
                LOG.info(() -> String.format("Processed %d outbox events", events.size()));
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error processing outbox events", e);
        }
    }

    private void processEvent(OutboxEvent event) {
        try {
            switch (event.getEventType()) {
                case "NotificationCreated" -> handleNotificationCreated(event);
                default -> {
                    LOG.warning(() -> String.format("Unknown event type: %s", event.getEventType()));
                    outboxService.markFailed(event.getId(), "Unknown event type");
                    return;
                }
            }

            outboxService.markDone(event.getId());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error processing outbox event: " + event.getId(), e);
            outboxService.markFailed(event.getId(), e.getMessage());
        }
    }

    private void handleNotificationCreated(OutboxEvent event) {
        var notification = notificationService.findById(event.getAggregateId());
        if (notification == null) {
            throw new IllegalStateException("Notification not found: " + event.getAggregateId());
        }

        var userIds = notificationService.getRecipientUserIds(event.getAggregateId());
        var channels = notificationService.getChannels(event.getAggregateId());

        LOG.info(() -> String.format("Creating delivery tasks for notification %s: %d users, %d channels",
                event.getAggregateId(), userIds.size(), channels.size()));

        deliveryTaskService.createTasks(event.getAggregateId(), userIds, channels);
    }
}
