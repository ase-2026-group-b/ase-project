package at.aau.ase.messaging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, Long> {

    /** All members of one conversation including their user data. */
    @Query("SELECT p FROM ConversationParticipant p JOIN FETCH p.user WHERE p.conversationId = :conversationId")
    List<ConversationParticipant> findByConversation(Long conversationId);

    /** All members of all conversations the user takes part in, loaded with a single query. */
    @Query("""
            SELECT p FROM ConversationParticipant p JOIN FETCH p.user
            WHERE p.conversationId IN (
                SELECT own.conversationId FROM ConversationParticipant own WHERE own.user.id = :userId)
            """)
    List<ConversationParticipant> findForConversationsOf(Long userId);
}
