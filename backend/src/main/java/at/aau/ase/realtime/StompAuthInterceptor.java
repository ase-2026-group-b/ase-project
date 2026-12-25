package at.aau.ase.realtime;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Secures the WebSocket connection. Browsers cannot set an Authorization header on the WebSocket
 * handshake, so the access token is sent in the STOMP CONNECT frame and checked here.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    /** Exact list: a wildcard subscription could otherwise match the queues of other users. */
    private static final Set<String> ALLOWED_SUBSCRIPTIONS = Set.of(
            "/user" + WebSocketConfig.MESSAGES_QUEUE,
            "/user" + WebSocketConfig.NOTIFICATIONS_QUEUE);

    private final JwtDecoder jwtDecoder;

    public StompAuthInterceptor(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    /** Called for every frame sent by a client; throwing an exception closes the connection. */
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            // heartbeats and internal messages carry no STOMP command
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            accessor.setUser(authenticate(accessor));
        } else if (command == StompCommand.SUBSCRIBE) {
            checkSubscription(accessor);
        } else if (command == StompCommand.SEND) {
            // Messages are sent over REST, where they are validated, authorized and stored
            throw new MessageDeliveryException("Sending over the WebSocket is not supported");
        }
        return message;
    }

    /** The name of the returned principal is the user id (JWT subject), which is used for routing. */
    private JwtAuthenticationToken authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new MessageDeliveryException("Access token is missing");
        }
        try {
            return new JwtAuthenticationToken(jwtDecoder.decode(header.substring(BEARER_PREFIX.length())));
        } catch (JwtException exception) {
            throw new MessageDeliveryException("Access token is invalid");
        }
    }

    /** Users may only subscribe to their own queues. */
    private void checkSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (accessor.getUser() == null || destination == null || !ALLOWED_SUBSCRIPTIONS.contains(destination)) {
            throw new MessageDeliveryException("Subscription is not allowed");
        }
    }
}
