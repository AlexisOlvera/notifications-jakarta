package org.eclipse.jakarta.notification.dispatcher;

import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.entity.DeliveryTask;
import org.eclipse.jakarta.notification.entity.Notification;

/**
 * Interface for channel-specific delivery dispatchers.
 */
public interface ChannelDispatcher {

    /**
     * Returns the channel this dispatcher handles.
     */
    Channel getChannel();

    /**
     * Dispatches a notification to a user via this channel.
     * 
     * @param task         The delivery task containing user and notification info
     * @param notification The notification to deliver
     * @throws Exception if delivery fails
     */
    void dispatch(DeliveryTask task, Notification notification) throws Exception;
}
