package at.aau.ase.contact;

/** There is already a request or a contact between the two users. */
public class ContactAlreadyExistsException extends RuntimeException {

    public ContactAlreadyExistsException() {
        super("A contact or contact request already exists");
    }
}
