package at.aau.ase.contact;

/** The user tried to add themselves as a contact. */
public class InvalidContactRequestException extends RuntimeException {

    public InvalidContactRequestException() {
        super("You cannot send a contact request to yourself");
    }
}
