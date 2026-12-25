package at.aau.ase.notification;

/**
 * Reason for a notification. It also defines what the reference id of the notification points to.
 */
public enum NotificationType {
    /** Somebody wants to connect; reference: contact id. */
    CONNECTION_REQUEST,
    /** A sent contact request was accepted; reference: contact id. */
    CONNECTION_ACCEPTED,
    /** New messages in a conversation; reference: conversation id. */
    MESSAGE,
    /** The status of an own application changed; reference: application id. */
    APPLICATION_STATUS_CHANGED
}
