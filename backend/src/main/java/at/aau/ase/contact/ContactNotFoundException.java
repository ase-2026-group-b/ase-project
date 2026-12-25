package at.aau.ase.contact;

/** There is no open contact request with this id that the user may answer or withdraw. */
public class ContactNotFoundException extends RuntimeException {

    public ContactNotFoundException(Long id) {
        super("Contact request not found: " + id);
    }
}
