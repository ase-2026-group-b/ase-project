package at.aau.ase.contact;

import at.aau.ase.messaging.Conversation;
import at.aau.ase.messaging.ConversationService;
import at.aau.ase.notification.NotificationService;
import at.aau.ase.notification.NotificationType;
import at.aau.ase.user.User;
import at.aau.ase.user.UserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business rules for contact requests. Two users can only write to each other after a request was
 * accepted, because the conversation is created at that moment.
 */
@Service
public class ContactService {

    private final ContactRepository contactRepository;
    private final UserService userService;
    private final ConversationService conversationService;
    private final NotificationService notificationService;

    public ContactService(ContactRepository contactRepository, UserService userService,
                          ConversationService conversationService, NotificationService notificationService) {
        this.contactRepository = contactRepository;
        this.userService = userService;
        this.conversationService = conversationService;
        this.notificationService = notificationService;
    }

    /** Returns open requests (sent and received) and accepted contacts. */
    @Transactional(readOnly = true)
    public List<Contact> getContacts(Long userId) {
        return contactRepository.findAllOf(userId);
    }

    /** Sends a contact request and notifies the addressee. */
    @Transactional
    public Contact request(Long requesterId, Long addresseeId) {
        if (requesterId.equals(addresseeId)) {
            throw new InvalidContactRequestException();
        }
        User requester = userService.getUser(requesterId);
        User addressee = userService.getUser(addresseeId);
        if (contactRepository.existsBetween(requesterId, addresseeId)) {
            throw new ContactAlreadyExistsException();
        }

        Contact contact = save(new Contact(requester, addressee));
        notificationService.notifyUser(addresseeId, NotificationType.CONNECTION_REQUEST,
                requester.getFullName() + " wants to connect with you", contact.getId());
        return contact;
    }

    /** Accepts a received request, opens the conversation and notifies the requester. */
    @Transactional
    public Contact accept(Long userId, Long contactId) {
        Contact contact = contactRepository.findForUpdate(contactId)
                .filter(Contact::isPending)
                .filter(candidate -> candidate.isAddressedTo(userId))
                .orElseThrow(() -> new ContactNotFoundException(contactId));

        Conversation conversation = conversationService.create(
                List.of(contact.getRequester(), contact.getAddressee()));
        contact.accept(conversation.getId());

        notificationService.markReadByReference(userId, NotificationType.CONNECTION_REQUEST, contactId);
        notificationService.notifyUser(contact.getRequester().getId(), NotificationType.CONNECTION_ACCEPTED,
                contact.getAddressee().getFullName() + " accepted your contact request", contactId);
        return contact;
    }

    /**
     * Declines a received request or withdraws a sent one. The other user is not notified.
     * Accepted contacts cannot be removed this way.
     */
    @Transactional
    public void deleteRequest(Long userId, Long contactId) {
        Contact contact = contactRepository.findForUpdate(contactId)
                .filter(Contact::isPending)
                .filter(candidate -> candidate.isAddressedTo(userId) || candidate.isRequestedBy(userId))
                .orElseThrow(() -> new ContactNotFoundException(contactId));

        notificationService.markReadByReference(
                contact.getAddressee().getId(), NotificationType.CONNECTION_REQUEST, contactId);
        contactRepository.delete(contact);
    }

    /** The unique index catches the case that both users send a request at the same moment. */
    private Contact save(Contact contact) {
        try {
            return contactRepository.saveAndFlush(contact);
        } catch (DataIntegrityViolationException exception) {
            throw new ContactAlreadyExistsException();
        }
    }
}
