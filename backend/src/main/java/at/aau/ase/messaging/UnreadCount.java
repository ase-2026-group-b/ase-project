package at.aau.ase.messaging;

/** Query result: number of unread messages in one conversation. */
public record UnreadCount(Long conversationId, Long count) {
}
