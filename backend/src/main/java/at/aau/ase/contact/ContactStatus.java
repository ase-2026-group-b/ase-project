package at.aau.ase.contact;

/** State of a contact. Declined requests are deleted, so they need no state of their own. */
public enum ContactStatus {
    /** Request was sent but not answered yet. */
    PENDING,
    /** Both users are contacts and can write messages to each other. */
    ACCEPTED
}
