package org.eclipse.jakarta.notification.websocket;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.websocket.Session;
import org.eclipse.jakarta.notification.dto.WsOutboundMessage;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Registry for WebSocket sessions by user ID.
 * Per-instance registry (not shared across cluster).
 */
@ApplicationScoped
public class SessionRegistry {

    private static final Logger LOG = Logger.getLogger(SessionRegistry.class.getName());

    private final Map<String, Set<Session>> sessionsByUser = new ConcurrentHashMap<>();
    private final Jsonb jsonb = JsonbBuilder.create();

    /**
     * Registers a session for a user.
     */
    public void register(String userId, Session session) {
        sessionsByUser.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(session);
        LOG.info(() -> String.format("Registered session %s for user %s (total sessions: %d)",
                session.getId(), userId, getSessionCount(userId)));
    }

    /**
     * Unregisters a session for a user.
     */
    public void unregister(String userId, Session session) {
        Set<Session> sessions = sessionsByUser.get(userId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                sessionsByUser.remove(userId);
            }
        }
        LOG.info(() -> String.format("Unregistered session %s for user %s (remaining sessions: %d)",
                session.getId(), userId, getSessionCount(userId)));
    }

    /**
     * Gets all sessions for a user.
     */
    public Set<Session> getSessions(String userId) {
        return sessionsByUser.getOrDefault(userId, Collections.emptySet());
    }

    /**
     * Gets the number of active sessions for a user.
     */
    public int getSessionCount(String userId) {
        Set<Session> sessions = sessionsByUser.get(userId);
        return sessions != null ? sessions.size() : 0;
    }

    /**
     * Sends a message to all sessions of a user.
     * 
     * @param userId  The user ID
     * @param message The message to send
     * @return true if at least one session was available, false otherwise
     */
    public boolean sendToUser(String userId, WsOutboundMessage message) {
        Set<Session> sessions = getSessions(userId);
        if (sessions.isEmpty()) {
            return false;
        }

        String json = jsonb.toJson(message);
        int sentCount = 0;

        for (Session session : sessions) {
            if (session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(json);
                    sentCount++;
                } catch (IOException e) {
                    LOG.log(Level.WARNING, "Failed to send message to session " + session.getId(), e);
                }
            }
        }

        final int finalSentCount = sentCount;
        LOG.fine(() -> String.format("Sent message to %d/%d sessions for user %s",
                finalSentCount, sessions.size(), userId));
        return sentCount > 0;
    }

    /**
     * Sends a message to a specific session.
     */
    public void sendToSession(Session session, WsOutboundMessage message) {
        if (session.isOpen()) {
            try {
                String json = jsonb.toJson(message);
                session.getBasicRemote().sendText(json);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Failed to send message to session " + session.getId(), e);
            }
        }
    }
}
