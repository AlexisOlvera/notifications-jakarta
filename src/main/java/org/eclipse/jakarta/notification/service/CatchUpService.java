package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.websocket.Session;
import org.eclipse.jakarta.notification.domain.Channel;
import org.eclipse.jakarta.notification.domain.WsMode;
import org.eclipse.jakarta.notification.dto.DialogItem;
import org.eclipse.jakarta.notification.dto.InboxItem;
import org.eclipse.jakarta.notification.dto.WsOutboundMessage;
import org.eclipse.jakarta.notification.entity.Notification;
import org.eclipse.jakarta.notification.websocket.SessionRegistry;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service for handling WebSocket catch-up on connection.
 * Sends today's notifications that weren't delivered via WebSocket.
 */
@Stateless
public class CatchUpService {

    private static final Logger LOG = Logger.getLogger(CatchUpService.class.getName());

    @PersistenceContext(unitName = "notificationPU")
    private EntityManager em;

    @Inject
    private SessionRegistry sessionRegistry;

    @Inject
    private DeliveryReceiptService deliveryReceiptService;

    /**
     * Sends today's undelivered notifications to a newly connected user.
     * 
     * @param userId  The user ID
     * @param session The WebSocket session
     */
    public void catchUpToday(String userId, Session session) {
        // Get start of today in server's timezone
        LocalDate today = LocalDate.now();
        Instant startOfDay = today.atStartOfDay(ZoneId.systemDefault()).toInstant();

        // Find notifications for this user created today that don't have a WebSocket
        // delivery receipt
        List<Notification> notifications = em.createQuery(
                """
                        SELECT n FROM Notification n
                        JOIN n.recipients r
                        WHERE r.userId = :userId
                          AND n.createdAt >= :startOfDay
                          AND n.wsMode <> :noneMode
                          AND NOT EXISTS (
                              SELECT 1 FROM DeliveryReceipt dr
                              WHERE dr.notificationId = n.id
                                AND dr.userId = :userId
                                AND dr.channel = :wsChannel
                          )
                        ORDER BY n.createdAt ASC
                        """, Notification.class)
                .setParameter("userId", userId)
                .setParameter("startOfDay", startOfDay)
                .setParameter("noneMode", WsMode.NONE)
                .setParameter("wsChannel", Channel.WEBSOCKET)
                .getResultList();

        LOG.info(() -> String.format("Catch-up for user %s: found %d undelivered notifications today",
                userId, notifications.size()));

        for (Notification notification : notifications) {
            sendCatchUpNotification(userId, session, notification);
        }
    }

    private void sendCatchUpNotification(String userId, Session session, Notification notification) {
        WsOutboundMessage message = buildMessage(notification);
        if (message == null) {
            return;
        }

        // Send to this specific session
        sessionRegistry.sendToSession(session, message);

        // Record delivery receipt (idempotent)
        deliveryReceiptService.recordDelivery(notification.getId(), userId, Channel.WEBSOCKET);

        LOG.fine(() -> String.format("Catch-up sent notification %s to user %s",
                notification.getId(), userId));
    }

    private WsOutboundMessage buildMessage(Notification notification) {
        return switch (notification.getWsMode()) {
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
