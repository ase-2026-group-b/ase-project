package at.aau.ase.notification.dto;

import at.aau.ase.notification.Notification;
import at.aau.ase.notification.NotificationType;

import java.time.Instant;

/** Notification as sent to its recipient, over REST and over the WebSocket. */
public record NotificationResponse(
        Long id, NotificationType type, String text, Long referenceId, boolean read, Instant createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getType(), notification.getText(),
                notification.getReferenceId(), notification.isRead(), notification.getCreatedAt());
    }
}
