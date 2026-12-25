package at.aau.ase.messaging;

/** The conversation does not exist or the user is not one of its participants. */
public class ConversationNotFoundException extends RuntimeException {

    public ConversationNotFoundException(Long id) {
        super("Conversation not found: " + id);
    }
}
