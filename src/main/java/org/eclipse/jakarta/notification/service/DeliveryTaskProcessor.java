package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.eclipse.jakarta.notification.dispatcher.ChannelDispatcher;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.entity.DeliveryTask;
import org.eclipse.jakarta.notification.entity.Notification;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Scheduled processor for delivery tasks.
 * Processes pending tasks and dispatches to appropriate channels.
 */
@Singleton
@Startup
public class DeliveryTaskProcessor {

    private static final Logger LOG = Logger.getLogger(DeliveryTaskProcessor.class.getName());
    private static final int BATCH_SIZE = 20;

    @Inject
    private DeliveryTaskService deliveryTaskService;

    @Inject
    private NotificationService notificationService;

    @Inject
    @Any
    private Instance<ChannelDispatcher> dispatchers;

    private Map<Channel, ChannelDispatcher> dispatcherMap;

    /**
     * Initializes the dispatcher map on first use.
     */
    private Map<Channel, ChannelDispatcher> getDispatcherMap() {
        if (dispatcherMap == null) {
            dispatcherMap = new HashMap<>();
            for (ChannelDispatcher dispatcher : dispatchers) {
                dispatcherMap.put(dispatcher.getChannel(), dispatcher);
            }
            LOG.info(() -> String.format("Initialized %d channel dispatchers", dispatcherMap.size()));
        }
        return dispatcherMap;
    }

    /**
     * Processes delivery tasks every 3 seconds for each channel.
     */
    @Schedule(second = "*/3", minute = "*", hour = "*", persistent = false)
    public void processDeliveryTasks() {
        for (Channel channel : Channel.values()) {
            processChannel(channel);
        }
    }

    private void processChannel(Channel channel) {
        try {
            List<DeliveryTask> tasks = deliveryTaskService.claimTasks(channel, BATCH_SIZE);

            for (DeliveryTask task : tasks) {
                processTask(task);
            }

            if (!tasks.isEmpty()) {
                LOG.fine(() -> String.format("Processed %d %s delivery tasks", tasks.size(), channel));
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error processing " + channel + " delivery tasks", e);
        }
    }

    private void processTask(DeliveryTask task) {
        try {
            ChannelDispatcher dispatcher = getDispatcherMap().get(task.getChannel());
            if (dispatcher == null) {
                LOG.warning(() -> String.format("No dispatcher found for channel: %s", task.getChannel()));
                deliveryTaskService.markFailed(task.getId(), "No dispatcher for channel");
                return;
            }

            Notification notification = notificationService.findById(task.getNotificationId());
            if (notification == null) {
                deliveryTaskService.markFailed(task.getId(), "Notification not found");
                return;
            }

            dispatcher.dispatch(task, notification);
            deliveryTaskService.markSent(task.getId());

        } catch (Exception e) {
            LOG.log(Level.WARNING, "Error dispatching task: " + task.getId(), e);
            deliveryTaskService.markFailed(task.getId(), e.getMessage());
        }
    }
}
