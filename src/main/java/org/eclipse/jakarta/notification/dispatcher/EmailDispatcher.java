package org.eclipse.jakarta.notification.dispatcher;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.entity.DeliveryTask;
import org.eclipse.jakarta.notification.entity.Notification;

import java.util.logging.Logger;

/**
 * Stub dispatcher for Email channel.
 * TODO: Implement actual email sending logic.
 */
@ApplicationScoped
public class EmailDispatcher implements ChannelDispatcher {

    private static final Logger LOG = Logger.getLogger(EmailDispatcher.class.getName());

    @Override
    public Channel getChannel() {
        return Channel.EMAIL;
    }

    @Override
    public void dispatch(DeliveryTask task, Notification notification) throws Exception {
        // STUB: In production, implement actual email sending
        // Example: emailService.send(userId, notification.getTitle(),
        // notification.getBody())

        LOG.info(() -> String.format(
                "EMAIL STUB: Would send email to userId=%s, subject='%s'",
                task.getUserId(),
                notification.getTitle()));

        // TODO: Integrate with your email service
        // - Look up user's email address from user service
        // - Format email template
        // - Send via SMTP or email API
    }
}
