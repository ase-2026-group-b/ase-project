package at.aau.ase.notification;

import at.aau.ase.realtime.RealtimeEvent;
import at.aau.ase.realtime.WebSocketConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests the business rules in isolation, without Spring context and database. */
class NotificationServiceTest {

    private static final Long RECIPIENT_ID = 1L;
    private static final Long CONVERSATION_ID = 10L;

    private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final NotificationService notificationService =
            new NotificationService(notificationRepository, eventPublisher);

    @Test
    void newNotificationIsStoredAndPushedToRecipient() {
        notificationService.notifyUser(RECIPIENT_ID, NotificationType.MESSAGE, "New message", CONVERSATION_ID);

        ArgumentCaptor<Notification> stored = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(stored.capture());
        assertThat(stored.getValue().getRecipientId()).isEqualTo(RECIPIENT_ID);
        assertThat(stored.getValue().getText()).isEqualTo("New message");

        ArgumentCaptor<RealtimeEvent> event = ArgumentCaptor.forClass(RealtimeEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue().userId()).isEqualTo(RECIPIENT_ID);
        assertThat(event.getValue().destination()).isEqualTo(WebSocketConfig.NOTIFICATIONS_QUEUE);
    }

    @Test
    void unreadNotificationAboutSameObjectIsReused() {
        Notification unread = new Notification(
                RECIPIENT_ID, NotificationType.MESSAGE, "Old text", CONVERSATION_ID);
        when(notificationRepository.findFirstByRecipientIdAndTypeAndReferenceIdAndReadFalse(
                RECIPIENT_ID, NotificationType.MESSAGE, CONVERSATION_ID)).thenReturn(Optional.of(unread));

        notificationService.notifyUser(RECIPIENT_ID, NotificationType.MESSAGE, "New text", CONVERSATION_ID);

        verify(notificationRepository).save(unread);
        assertThat(unread.getText()).isEqualTo("New text");
    }
}
