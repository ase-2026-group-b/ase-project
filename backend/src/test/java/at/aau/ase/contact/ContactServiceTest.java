package at.aau.ase.contact;

import at.aau.ase.messaging.Conversation;
import at.aau.ase.messaging.ConversationService;
import at.aau.ase.notification.NotificationService;
import at.aau.ase.notification.NotificationType;
import at.aau.ase.user.User;
import at.aau.ase.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Tests the business rules in isolation, without Spring context and database. */
class ContactServiceTest {

    private static final Long CONTACT_ID = 5L;
    private static final Long ANNA_ID = 1L;
    private static final Long BEN_ID = 2L;

    private final ContactRepository contactRepository = mock(ContactRepository.class);
    private final UserService userService = mock(UserService.class);
    private final ConversationService conversationService = mock(ConversationService.class);
    private final NotificationService notificationService = mock(NotificationService.class);
    private final ContactService contactService = new ContactService(
            contactRepository, userService, conversationService, notificationService);

    private final User anna = user(ANNA_ID, "Anna");
    private final User ben = user(BEN_ID, "Ben");
    private final Contact requestFromAnna = new Contact(anna, ben);

    @BeforeEach
    void setUp() {
        when(userService.getUser(ANNA_ID)).thenReturn(anna);
        when(userService.getUser(BEN_ID)).thenReturn(ben);
        when(contactRepository.findForUpdate(CONTACT_ID)).thenReturn(Optional.of(requestFromAnna));
    }

    @Test
    void acceptOpensConversationAndNotifiesRequester() {
        Conversation conversation = new Conversation();
        ReflectionTestUtils.setField(conversation, "id", 10L);
        when(conversationService.create(List.of(anna, ben))).thenReturn(conversation);

        Contact contact = contactService.accept(BEN_ID, CONTACT_ID);

        assertThat(contact.getStatus()).isEqualTo(ContactStatus.ACCEPTED);
        assertThat(contact.getConversationId()).isEqualTo(10L);
        verify(notificationService).notifyUser(ANNA_ID, NotificationType.CONNECTION_ACCEPTED,
                "Ben Test accepted your contact request", CONTACT_ID);
    }

    @Test
    void requesterCannotAcceptOwnRequest() {
        assertThatThrownBy(() -> contactService.accept(ANNA_ID, CONTACT_ID))
                .isInstanceOf(ContactNotFoundException.class);

        assertThat(requestFromAnna.isPending()).isTrue();
        verifyNoInteractions(conversationService, notificationService);
    }

    @Test
    void simultaneousRequestIsReportedAsExistingContact() {
        when(contactRepository.saveAndFlush(any(Contact.class)))
                .thenThrow(new DataIntegrityViolationException("unique index"));

        assertThatThrownBy(() -> contactService.request(ANNA_ID, BEN_ID))
                .isInstanceOf(ContactAlreadyExistsException.class);

        verifyNoInteractions(notificationService);
    }

    private static User user(Long id, String firstName) {
        User user = new User(firstName + "@example.com", "hash", firstName, "Test");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
