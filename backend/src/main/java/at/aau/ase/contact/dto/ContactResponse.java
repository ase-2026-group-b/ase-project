package at.aau.ase.contact.dto;

import at.aau.ase.contact.Contact;
import at.aau.ase.contact.ContactStatus;
import at.aau.ase.user.dto.PersonResponse;

/**
 * Contact from the view of the logged-in user.
 *
 * @param person         the other user
 * @param incoming       true if the logged-in user received the request
 * @param conversationId null until the request is accepted
 */
public record ContactResponse(
        Long id, PersonResponse person, ContactStatus status, boolean incoming, Long conversationId) {

    public static ContactResponse from(Contact contact, Long viewerId) {
        boolean incoming = contact.isAddressedTo(viewerId);
        PersonResponse person = PersonResponse.from(incoming ? contact.getRequester() : contact.getAddressee());
        return new ContactResponse(
                contact.getId(), person, contact.getStatus(), incoming, contact.getConversationId());
    }
}
