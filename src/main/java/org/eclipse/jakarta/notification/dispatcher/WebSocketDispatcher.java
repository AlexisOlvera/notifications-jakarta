package org.eclipse.jakarta.notification.dispatcher;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.domain.WsMode;
import org.eclipse.jakarta.notification.dto.DialogItem;
import org.eclipse.jakarta.notification.dto.InboxItem;
import org.eclipse.jakarta.notification.dto.WsOutboundMessage;
import org.eclipse.jakarta.notification.entity.DeliveryTask;
import org.eclipse.jakarta.notification.entity.Notification;
import org.eclipse.jakarta.notification.service.DeliveryReceiptService;
import org.eclipse.jakarta.notification.websocket.SessionRegistry;

import java.util.logging.Logger;

/**
 * Dispatcher for WebSocket channel delivery.
 */
@ApplicationScoped
public class WebSocketDispatcher implements ChannelDispatcher {

    private static final Logger LOG = Logger.getLogger(WebSocketDispatcher.class.getName());

    @Inject
    private SessionRegistry sessionRegistry;

    @Inject
    private DeliveryReceiptService deliveryReceiptService;

    @Override
    public Channel getChannel() {
        return Channel.WEBSOCKET;
    }

    @Override
    public void dispatch(DeliveryTask task, Notification notification) throws Exception {
        String userId = task.getUserId();

        // Build the appropriate message based on WsMode
        WsOutboundMessage message = buildMessage(notification);

        if (message == null) {
            LOG.fine(() -> String.format("Notification %s has WsMode=NONE, skipping WebSocket dispatch",
                    notification.getId()));
            return;
        }

        // Send to all active sessions of the user
        boolean sent = sessionRegistry.sendToUser(userId, message);

        if (sent) {
            // Record delivery receipt for idempotency
            deliveryReceiptService.recordDelivery(notification.getId(), userId, Channel.WEBSOCKET);
            LOG.info(() -> String.format("Delivered notification %s to user %s via WebSocket",
                    notification.getId(), userId));
        } else {
            // User has no active sessions - this is not necessarily an error
            // They will receive via catch-up when they connect
            LOG.fine(() -> String.format("User %s has no active WebSocket sessions for notification %s",
                    userId, notification.getId()));
            // Still record as delivered since we attempted
            deliveryReceiptService.recordDelivery(notification.getId(), userId, Channel.WEBSOCKET);
        }
    }

    private WsOutboundMessage buildMessage(Notification notification) {
        WsMode mode = notification.getWsMode();

        return switch (mode) {
            case DIALOG -> WsOutboundMessage.dialogItem(
                    DialogItem.builder()
                            .notificationId(notification.getId())
                            .title(notification.getTitle())
                            .body(notification.getBody())
                            .createdAt(notification.getCreatedAt())
                            .dialogGroupKey(notification.getWsDialogGroupKey())
                            .build());
            case INBOX -> WsOutboundMessage.inboxItem(
                    InboxItem.builder()
                            .notificationId(notification.getId())
                            .title(notification.getTitle())
                            .body(notification.getBody())
                            .createdAt(notification.getCreatedAt())
                            .build());
            case NONE -> null;
        };
    }
}
