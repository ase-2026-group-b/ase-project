package at.aau.ase.messaging;

import at.aau.ase.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Membership of a user in a conversation. Only participants can read and write its messages.
 */
@Entity
@Table(name = "conversation_participants")
public class ConversationParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false)
    private Long conversationId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Id of the newest message the user has seen, 0 if none. */
    @Column(name = "last_read_message_id", nullable = false)
    private long lastReadMessageId;

    protected ConversationParticipant() {
        // required by JPA
    }

    public ConversationParticipant(Long conversationId, User user) {
        this.conversationId = conversationId;
        this.user = user;
    }

    /** Never moves backwards, so an outdated request cannot make messages unread again. */
    public void markReadUpTo(long messageId) {
        this.lastReadMessageId = Math.max(lastReadMessageId, messageId);
    }

    public Long getConversationId() {
        return conversationId;
    }

    public User getUser() {
        return user;
    }

    public long getLastReadMessageId() {
        return lastReadMessageId;
    }
}
