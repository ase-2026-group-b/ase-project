package at.aau.ase.realtime;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Delivers {@link RealtimeEvent}s to all open WebSocket sessions of the addressed user.
 */
@Component
public class RealtimePublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimePublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Runs only after the database commit, so clients never see data that was rolled back.
     * If the user is offline nothing is sent; the client loads the stored data over REST later.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(RealtimeEvent event) {
        messagingTemplate.convertAndSendToUser(event.userId().toString(), event.destination(), event.payload());
    }
}
