package at.aau.ase.realtime;

import at.aau.ase.security.JwtService;
import at.aau.ase.security.SecurityConfig;
import at.aau.ase.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for the access rules of the WebSocket connection.
 */
class StompAuthInterceptorTest {

    private final SecurityConfig securityConfig = new SecurityConfig("test-secret-with-at-least-32-bytes-length");
    private final StompAuthInterceptor interceptor = new StompAuthInterceptor(securityConfig.jwtDecoder());

    @Test
    void connectWithValidTokenIdentifiesTheUser() {
        StompHeaderAccessor accessor = frame(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + tokenFor(42L));

        send(accessor);

        assertThat(accessor.getUser().getName()).isEqualTo("42");
    }

    @Test
    void connectWithoutTokenIsRejected() {
        assertRejected(frame(StompCommand.CONNECT));
    }

    @Test
    void connectWithInvalidTokenOrWrongSchemeIsRejected() {
        StompHeaderAccessor invalid = frame(StompCommand.CONNECT);
        invalid.setNativeHeader("Authorization", "Bearer nonsense");
        assertRejected(invalid);

        StompHeaderAccessor wrongScheme = frame(StompCommand.CONNECT);
        wrongScheme.setNativeHeader("Authorization", tokenFor(42L));
        assertRejected(wrongScheme);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/user/queue/messages", "/user/queue/notifications"})
    void ownQueuesCanBeSubscribed(String destination) {
        StompHeaderAccessor accessor = subscription(destination);

        assertThat(send(accessor)).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/queue/**", "/queue/messages", "/queue/messages-user123", "/user/queue/**",
            "/user/7/queue/messages"})
    void foreignQueuesAndWildcardsCannotBeSubscribed(String destination) {
        assertRejected(subscription(destination));
    }

    @Test
    void subscriptionWithoutLoginIsRejected() {
        StompHeaderAccessor accessor = subscription("/user/queue/messages");
        accessor.setUser(null);

        assertRejected(accessor);
    }

    @Test
    void clientsCannotSendMessagesOverTheWebSocket() {
        StompHeaderAccessor accessor = frame(StompCommand.SEND);
        accessor.setDestination("/user/7/queue/messages");

        assertRejected(accessor);
    }

    private StompHeaderAccessor frame(StompCommand command) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        // like in production, where the interceptor sets the user on the original message
        accessor.setLeaveMutable(true);
        return accessor;
    }

    private StompHeaderAccessor subscription(String destination) {
        StompHeaderAccessor accessor = frame(StompCommand.SUBSCRIBE);
        accessor.setUser(() -> "42");
        accessor.setDestination(destination);
        return accessor;
    }

    private Message<?> send(StompHeaderAccessor accessor) {
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        return interceptor.preSend(message, mock(MessageChannel.class));
    }

    private void assertRejected(StompHeaderAccessor accessor) {
        assertThatThrownBy(() -> send(accessor)).isInstanceOf(MessageDeliveryException.class);
    }

    private String tokenFor(Long userId) {
        User user = new User("anna@example.com", "hash", "Anna", "Muster");
        ReflectionTestUtils.setField(user, "id", userId);
        return new JwtService(securityConfig.jwtEncoder(), Duration.ofHours(1)).createToken(user);
    }
}
