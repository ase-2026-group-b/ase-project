package at.aau.ase.messaging;

import at.aau.ase.notification.NotificationService;
import at.aau.ase.notification.NotificationType;
import at.aau.ase.realtime.RealtimeEvent;
import at.aau.ase.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Tests the business rules in isolation, without Spring context and database. */
class ConversationServiceUnitTest {

    private static final Long CONVERSATION_ID = 10L;
    private static final Long ANNA_ID = 1L;
    private static final Long BEN_ID = 2L;
    private static final Long OUTSIDER_ID = 3L;

    private final ConversationParticipantRepository participantRepository =
            mock(ConversationParticipantRepository.class);
    private final MessageRepository messageRepository = mock(MessageRepository.class);
    private final NotificationService notificationService = mock(NotificationService.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

    private final ConversationParticipant ben =
            new ConversationParticipant(CONVERSATION_ID, user(BEN_ID, "Ben"));

    private ConversationService conversationService;

    @BeforeEach
    void setUp() {
        conversationService = new ConversationService(mock(ConversationRepository.class), participantRepository,
                messageRepository, notificationService, eventPublisher);
        when(participantRepository.findByConversation(CONVERSATION_ID)).thenReturn(List.of(
                new ConversationParticipant(CONVERSATION_ID, user(ANNA_ID, "Anna")), ben));
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void sendMessageStoresTrimmedContent() {
        Message message = conversationService.sendMessage(ANNA_ID, CONVERSATION_ID, "  Hello Ben \n");

        assertThat(message.getContent()).isEqualTo("Hello Ben");
        assertThat(message.getSenderId()).isEqualTo(ANNA_ID);
        verify(messageRepository).save(message);
    }

    @Test
    void sendMessageIsPushedToEverybodyButNotifiesOnlyTheOthers() {
        conversationService.sendMessage(ANNA_ID, CONVERSATION_ID, "Hello");

        ArgumentCaptor<RealtimeEvent> events = ArgumentCaptor.forClass(RealtimeEvent.class);
        verify(eventPublisher, times(2)).publishEvent(events.capture());
        assertThat(events.getAllValues()).extracting(RealtimeEvent::userId)
                .containsExactlyInAnyOrder(ANNA_ID, BEN_ID);
        verify(notificationService).notifyUser(
                BEN_ID, NotificationType.MESSAGE, "New message from Anna Test", CONVERSATION_ID);
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void outsiderCannotSendMessages() {
        assertThatThrownBy(() -> conversationService.sendMessage(OUTSIDER_ID, CONVERSATION_ID, "Hello"))
                .isInstanceOf(ConversationNotFoundException.class);

        verifyNoInteractions(messageRepository, notificationService, eventPublisher);
    }

    @Test
    void markReadUpdatesParticipantAndNotification() {
        Message latest = new Message(CONVERSATION_ID, ANNA_ID, "Hello");
        ReflectionTestUtils.setField(latest, "id", 42L);
        when(messageRepository.findFirstByConversationIdOrderByIdDesc(CONVERSATION_ID))
                .thenReturn(Optional.of(latest));

        conversationService.markRead(BEN_ID, CONVERSATION_ID);

        assertThat(ben.getLastReadMessageId()).isEqualTo(42L);
        verify(notificationService).markReadByReference(BEN_ID, NotificationType.MESSAGE, CONVERSATION_ID);
    }

    private static User user(Long id, String firstName) {
        User user = new User(firstName + "@example.com", "hash", firstName, "Test");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
