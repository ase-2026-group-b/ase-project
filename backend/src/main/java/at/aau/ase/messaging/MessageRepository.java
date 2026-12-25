package at.aau.ase.messaging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** One page of the history: the newest messages that are older than the given message id. */
    List<Message> findTop50ByConversationIdAndIdLessThanOrderByIdDesc(Long conversationId, Long beforeId);

    Optional<Message> findFirstByConversationIdOrderByIdDesc(Long conversationId);

    /** The newest message of each given conversation. */
    @Query("""
            SELECT m FROM Message m WHERE m.id IN (
                SELECT MAX(latest.id) FROM Message latest
                WHERE latest.conversationId IN :conversationIds GROUP BY latest.conversationId)
            """)
    List<Message> findLatest(Collection<Long> conversationIds);

    /** Counts unread messages per conversation; conversations without unread messages are missing. */
    @Query("""
            SELECT new at.aau.ase.messaging.UnreadCount(m.conversationId, COUNT(m))
            FROM Message m
            JOIN ConversationParticipant p ON p.conversationId = m.conversationId
            WHERE p.user.id = :userId AND m.id > p.lastReadMessageId AND m.senderId <> :userId
            GROUP BY m.conversationId
            """)
    List<UnreadCount> countUnread(Long userId);
}
