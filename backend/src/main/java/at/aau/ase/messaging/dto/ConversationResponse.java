package at.aau.ase.messaging.dto;

import at.aau.ase.messaging.ConversationSummary;
import at.aau.ase.user.dto.PersonResponse;

import java.util.List;

/** Entry of the conversation list; lastMessage is null if nothing has been written yet. */
public record ConversationResponse(
        Long id, List<PersonResponse> otherParticipants, MessageResponse lastMessage, long unreadCount) {

    public static ConversationResponse from(ConversationSummary summary) {
        return new ConversationResponse(
                summary.id(),
                summary.otherParticipants().stream().map(PersonResponse::from).toList(),
                summary.lastMessage() == null ? null : MessageResponse.from(summary.lastMessage()),
                summary.unreadCount());
    }
}
