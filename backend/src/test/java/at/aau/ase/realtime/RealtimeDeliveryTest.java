package at.aau.ase.realtime;

import at.aau.ase.ApiTestClient;
import at.aau.ase.ApiTestClient.TestUser;
import at.aau.ase.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.MimeType;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Acceptance tests for real-time delivery with a real server and real WebSocket connections.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RealtimeDeliveryTest {

    private static final int TIMEOUT_SECONDS = 10;

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SimpUserRegistry userRegistry;

    private WebSocketStompClient stompClient;
    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(mockMvc);
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JsonAsStringConverter());
    }

    @AfterEach
    void tearDown() {
        // also closes the sessions opened by the test
        stompClient.stop();
    }

    @Test
    void messageReachesBothParticipantsButNobodyElse() throws Exception {
        TestUser anna = api.createUser("Anna", "Muster");
        TestUser ben = api.createUser("Ben", "Beispiel");
        TestUser eve = api.createUser("Eve", "Fremd");
        long conversationId = api.connect(anna, ben);
        BlockingQueue<String> annasMessages = subscribe(anna, WebSocketConfig.MESSAGES_QUEUE);
        BlockingQueue<String> bensMessages = subscribe(ben, WebSocketConfig.MESSAGES_QUEUE);
        BlockingQueue<String> evesMessages = subscribe(eve, WebSocketConfig.MESSAGES_QUEUE);

        api.sendMessage(anna, conversationId, "Hello Ben");

        String received = bensMessages.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(JsonPath.<String>read(received, "$.content")).isEqualTo("Hello Ben");
        // the clients expect an ISO-8601 date as in the REST API
        assertThat(Instant.parse(JsonPath.<String>read(received, "$.createdAt"))).isNotNull();
        assertThat(annasMessages.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isEqualTo(received);
        assertThat(evesMessages.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void contactRequestIsPushedAsNotification() throws Exception {
        TestUser anna = api.createUser("Anna", "Muster");
        TestUser ben = api.createUser("Ben", "Beispiel");
        BlockingQueue<String> bensNotifications = subscribe(ben, WebSocketConfig.NOTIFICATIONS_QUEUE);

        api.requestContact(anna, ben);

        String received = bensNotifications.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(JsonPath.<String>read(received, "$.type")).isEqualTo("CONNECTION_REQUEST");
        assertThat(JsonPath.<Boolean>read(received, "$.read")).isFalse();
    }

    /** Without heartbeats a proxy would close connections on which nothing is written for a while. */
    @Test
    void serverOffersHeartbeats() throws Exception {
        TestUser anna = api.createUser("Anna", "Muster");
        CompletableFuture<StompHeaders> connectedHeaders = new CompletableFuture<>();
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + anna.token());

        stompClient.connectAsync("ws://localhost:" + port + WebSocketConfig.ENDPOINT, new WebSocketHttpHeaders(),
                connectHeaders, new StompSessionHandlerAdapter() {
                    @Override
                    public void afterConnected(StompSession session, StompHeaders headers) {
                        connectedHeaders.complete(headers);
                    }
                });

        assertThat(connectedHeaders.get(TIMEOUT_SECONDS, TimeUnit.SECONDS).getHeartbeat())
                .containsExactly(10_000, 10_000);
    }

    @Test
    void connectionWithInvalidTokenIsRefused() {
        assertThatThrownBy(() -> connect("nonsense")).isNotNull();
    }

    private StompSession connect(String token) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + token);
        return stompClient.connectAsync("ws://localhost:" + port + WebSocketConfig.ENDPOINT,
                        new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() { })
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    /** Opens a connection for the user and collects everything that arrives in the queue. */
    private BlockingQueue<String> subscribe(TestUser user, String queue) throws Exception {
        BlockingQueue<String> received = new LinkedBlockingQueue<>();
        connect(user.token()).subscribe("/user" + queue, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return String.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((String) payload);
            }
        });
        waitForSubscription(user);
        return received;
    }

    /** Subscribing is asynchronous, so the test waits until the server has registered it. */
    private void waitForSubscription(TestUser user) throws InterruptedException {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(TIMEOUT_SECONDS));
        while (userRegistry.findSubscriptions(subscription ->
                subscription.getSession().getUser().getName().equals(String.valueOf(user.id()))).isEmpty()) {
            assertThat(Instant.now()).as("subscription registered in time").isBefore(deadline);
            Thread.sleep(20);
        }
    }

    /** Passes JSON payloads to the test as plain text. */
    private static class JsonAsStringConverter extends StringMessageConverter {
        @Override
        public List<MimeType> getSupportedMimeTypes() {
            return List.of(MimeType.valueOf("application/json"));
        }
    }
}
