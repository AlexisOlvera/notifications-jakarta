package org.eclipse.jakarta.notification.dispatcher;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.entity.DeliveryTask;
import org.eclipse.jakarta.notification.entity.Notification;

import java.util.logging.Logger;

/**
 * Stub dispatcher for SMS channel.
 * TODO: Implement actual SMS sending logic.
 */
@ApplicationScoped
public class SmsDispatcher implements ChannelDispatcher {

    private static final Logger LOG = Logger.getLogger(SmsDispatcher.class.getName());

    @Override
    public Channel getChannel() {
        return Channel.SMS;
    }

    @Override
    public void dispatch(DeliveryTask task, Notification notification) throws Exception {
        // STUB: In production, implement actual SMS sending
        // Example: smsService.send(userId, notification.getBody())

        LOG.info(() -> String.format(
                "SMS STUB: Would send SMS to userId=%s, message='%s'",
                task.getUserId(),
                notification.getBody().substring(0, Math.min(notification.getBody().length(), 50))));

        // TODO: Integrate with your SMS provider
        // - Look up user's phone number from user service
        // - Send via Twilio, AWS SNS, or other SMS gateway
    }
}
