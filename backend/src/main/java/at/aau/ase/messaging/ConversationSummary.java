package at.aau.ase.messaging;

import at.aau.ase.user.User;

import java.util.List;

/**
 * Overview of a conversation from the view of one participant.
 *
 * @param otherParticipants everybody except the viewing user
 * @param lastMessage       newest message, null if nothing has been written yet
 */
public record ConversationSummary(
        Long id, List<User> otherParticipants, Message lastMessage, long unreadCount) {
}
