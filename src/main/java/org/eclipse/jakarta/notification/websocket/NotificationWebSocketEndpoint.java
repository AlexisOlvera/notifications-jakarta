package org.eclipse.jakarta.notification.websocket;

import jakarta.inject.Inject;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import org.eclipse.jakarta.notification.domain.ReadSource;
import org.eclipse.jakarta.notification.dto.WsClientMessage;
import org.eclipse.jakarta.notification.service.CatchUpService;
import org.eclipse.jakarta.notification.service.ReadReceiptService;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * WebSocket endpoint for real-time notifications.
 */
@ServerEndpoint(value = "/ws/notifications", configurator = CdiConfigurator.class)
public class NotificationWebSocketEndpoint {

    private static final Logger LOG = Logger.getLogger(NotificationWebSocketEndpoint.class.getName());
    private static final String USER_ID_KEY = "userId";

    private final Jsonb jsonb = JsonbBuilder.create();

    // Store userId per session for cleanup
    private final Map<Session, String> sessionUserMap = new ConcurrentHashMap<>();

    @Inject
    private SessionRegistry sessionRegistry;

    @Inject
    private CatchUpService catchUpService;

    @Inject
    private ReadReceiptService readReceiptService;

    @OnOpen
    public void onOpen(Session session) {
        String userId = resolveUserId(session);
        if (userId == null || userId.isBlank()) {
            LOG.warning("WebSocket connection rejected: no userId provided");
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "No userId"));
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Error closing session", e);
            }
            return;
        }

        sessionUserMap.put(session, userId);
        sessionRegistry.register(userId, session);

        LOG.info(() -> String.format("WebSocket opened for user %s, session %s", userId, session.getId()));

        // Perform catch-up for today's notifications
        try {
            catchUpService.catchUpToday(userId, session);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error during catch-up for user " + userId, e);
        }
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        String userId = sessionUserMap.get(session);
        if (userId == null) {
            LOG.warning("Received message from unregistered session");
            return;
        }

        try {
            WsClientMessage clientMessage = jsonb.fromJson(message, WsClientMessage.class);

            LOG.fine(() -> String.format("Received message from user %s: type=%s, ids=%s",
                    userId, clientMessage.type(), clientMessage.notificationIds()));

            ReadSource source = switch (clientMessage.type()) {
                case WsClientMessage.ACK_DIALOG_CLOSED -> ReadSource.DIALOG_CLOSED;
                case WsClientMessage.ACK_INBOX_OPENED -> ReadSource.INBOX_OPENED;
                default -> {
                    LOG.warning(() -> String.format("Unknown message type: %s", clientMessage.type()));
                    yield null;
                }
            };

            if (source != null && clientMessage.notificationIds() != null) {
                readReceiptService.markReadAndBroadcast(userId, clientMessage.notificationIds(), source);
            }

        } catch (Exception e) {
            LOG.log(Level.WARNING, "Error processing message from user " + userId, e);
        }
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        String userId = sessionUserMap.remove(session);
        if (userId != null) {
            sessionRegistry.unregister(userId, session);
            LOG.info(() -> String.format("WebSocket closed for user %s: %s", userId, reason.getReasonPhrase()));
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        String userId = sessionUserMap.get(session);
        LOG.log(Level.WARNING, "WebSocket error for user " + userId, error);
    }

    /**
     * Resolves the user ID from the session.
     * 
     * TODO: Integrate with your authentication system.
     * Options:
     * 1. From Principal: session.getUserPrincipal().getName()
     * 2. From query parameter: e.g., ?token=xxx then validate token
     * 3. From cookie/header set during HTTP upgrade
     * 
     * For now, uses query parameter "userId" for testing.
     */
    private String resolveUserId(Session session) {
        // Option 1: Try Principal (if authenticated)
        if (session.getUserPrincipal() != null) {
            return session.getUserPrincipal().getName();
        }

        // Option 2: Query parameter for testing/development
        // Example:
        // ws://localhost:8080/jakartaee-hello-world/ws/notifications?userId=user123
        String userId = session.getRequestParameterMap().getOrDefault("userId", java.util.List.of()).stream()
                .findFirst()
                .orElse(null);

        if (userId != null) {
            LOG.warning(() -> "Using userId from query parameter (development only): " + userId);
            return userId;
        }

        // TODO: Add token-based authentication
        // String token = session.getRequestParameterMap().getOrDefault("token",
        // List.of()).stream()
        // .findFirst().orElse(null);
        // if (token != null) {
        // return tokenService.validateAndGetUserId(token);
        // }

        return null;
    }
}
