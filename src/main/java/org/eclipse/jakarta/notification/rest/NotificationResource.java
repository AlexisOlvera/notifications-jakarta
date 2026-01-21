package org.eclipse.jakarta.notification.rest;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.jakarta.notification.dto.CreateNotificationRequest;
import org.eclipse.jakarta.notification.service.NotificationService;

import java.util.UUID;
import java.util.logging.Logger;

/**
 * REST resource for notification management.
 */
@Path("/notifications")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class NotificationResource {

    private static final Logger LOG = Logger.getLogger(NotificationResource.class.getName());

    @Inject
    private NotificationService notificationService;

    /**
     * Creates a new notification.
     * 
     * POST /rest/notifications
     * 
     * Example body:
     * {
     * "title": "New message",
     * "body": "You have a new message from John",
     * "wsMode": "DIALOG",
     * "wsDialogGroupKey": "messages",
     * "audiences": [
     * {"type": "GROUP", "value": "sales-team"},
     * {"type": "USER", "value": "user-123"}
     * ],
     * "channels": ["WEBSOCKET", "EMAIL"]
     * }
     */
    @POST
    public Response createNotification(CreateNotificationRequest request) {
        LOG.info(() -> String.format("Creating notification: %s", request.title()));

        try {
            UUID notificationId = notificationService.createNotification(request);
            return Response.status(Response.Status.CREATED)
                    .entity(new NotificationCreatedResponse(notificationId))
                    .build();
        } catch (Exception e) {
            LOG.severe("Error creating notification: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponse(e.getMessage()))
                    .build();
        }
    }

    /**
     * Gets a notification by ID.
     */
    @GET
    @Path("/{id}")
    public Response getNotification(@PathParam("id") UUID notificationId) {
        var notification = notificationService.findById(notificationId);
        if (notification == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse("Notification not found"))
                    .build();
        }
        return Response.ok(notification).build();
    }

    public record NotificationCreatedResponse(UUID notificationId) {
    }

    public record ErrorResponse(String error) {
    }
}
