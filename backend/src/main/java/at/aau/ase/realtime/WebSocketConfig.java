package at.aau.ase.realtime;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP over WebSocket, used only to push data from the server to the clients (see ADR-0003).
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /** Endpoint the clients connect to. */
    public static final String ENDPOINT = "/api/ws";

    /** New chat messages; clients subscribe to it with the prefix "/user". */
    public static final String MESSAGES_QUEUE = "/queue/messages";

    /** New or updated notifications; clients subscribe to it with the prefix "/user". */
    public static final String NOTIFICATIONS_QUEUE = "/queue/notifications";

    /** Interval for sending and expecting heartbeats; must be shorter than the proxy timeout in nginx.conf. */
    private static final long HEARTBEAT_MILLIS = 10_000;

    private final StompAuthInterceptor authInterceptor;
    private final TaskScheduler heartbeatScheduler;

    /** The scheduler is created by Spring's WebSocket support itself, so it can only be injected lazily. */
    public WebSocketConfig(StompAuthInterceptor authInterceptor,
                           @Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler heartbeatScheduler) {
        this.authInterceptor = authInterceptor;
        this.heartbeatScheduler = heartbeatScheduler;
    }

    /**
     * Any origin may open a connection. This is safe because authentication uses an explicit token
     * instead of cookies, so a foreign website cannot act on behalf of a logged-in user.
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(ENDPOINT).setAllowedOriginPatterns("*");
    }

    /**
     * The in-memory broker is sufficient as long as only one backend instance is running.
     * Heartbeats keep idle connections open and reveal broken ones; they are off without a scheduler.
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue")
                .setHeartbeatValue(new long[] {HEARTBEAT_MILLIS, HEARTBEAT_MILLIS})
                .setTaskScheduler(heartbeatScheduler);
    }

    /** Checks every incoming frame before it is processed. */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authInterceptor);
    }
}
