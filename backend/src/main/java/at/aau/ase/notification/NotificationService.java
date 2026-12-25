package at.aau.ase.notification;

import at.aau.ase.notification.dto.NotificationResponse;
import at.aau.ase.realtime.RealtimeEvent;
import at.aau.ase.realtime.WebSocketConfig;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Creates and manages notifications. They are stored and pushed only to the recipient and are never
 * part of public content such as a feed.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(NotificationRepository notificationRepository,
                               ApplicationEventPublisher eventPublisher) {
        this.notificationRepository = notificationRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Notifies one user. Several unread events about the same object are combined into one entry,
     * so an active chat does not flood the list.
     *
     * <p>Entry point for other features: the application feature is expected to call it with
     * {@link NotificationType#APPLICATION_STATUS_CHANGED} and the applicant as recipient.
     */
    @Transactional
    public void notifyUser(Long recipientId, NotificationType type, String text, Long referenceId) {
        Notification notification = notificationRepository
                .findFirstByRecipientIdAndTypeAndReferenceIdAndReadFalse(recipientId, type, referenceId)
                .orElseGet(() -> new Notification(recipientId, type, text, referenceId));
        notification.refresh(text);
        notificationRepository.save(notification);

        eventPublisher.publishEvent(new RealtimeEvent(
                recipientId, WebSocketConfig.NOTIFICATIONS_QUEUE, NotificationResponse.from(notification)));
    }

    /** Returns the newest notifications of the user, newest first. */
    @Transactional(readOnly = true)
    public List<Notification> getNotifications(Long userId) {
        return notificationRepository.findTop50ByRecipientIdOrderByCreatedAtDescIdDesc(userId);
    }

    /** Has no effect if the notification does not belong to the user. */
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        notificationRepository.markRead(notificationId, userId);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllRead(userId);
    }

    /** Used by other features when the user has dealt with the object the notification is about. */
    @Transactional
    public void markReadByReference(Long userId, NotificationType type, Long referenceId) {
        notificationRepository.markReadByReference(userId, type, referenceId);
    }
}
