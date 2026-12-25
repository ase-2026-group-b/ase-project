package at.aau.ase.messaging.dto;

import at.aau.ase.messaging.Message;

import java.time.Instant;

/** Message as sent to the participants, over REST and over the WebSocket. */
public record MessageResponse(Long id, Long conversationId, Long senderId, String content, Instant createdAt) {

    public static MessageResponse from(Message message) {
        return new MessageResponse(message.getId(), message.getConversationId(), message.getSenderId(),
                message.getContent(), message.getCreatedAt());
    }
}
