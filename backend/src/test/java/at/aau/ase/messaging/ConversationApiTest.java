package at.aau.ase.messaging;

import at.aau.ase.ApiTestClient;
import at.aau.ase.ApiTestClient.TestUser;
import at.aau.ase.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static at.aau.ase.ApiTestClient.body;
import static at.aau.ase.ApiTestClient.readId;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceptance tests for private conversations through the HTTP API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ConversationApiTest {

    @Autowired
    private MockMvc mockMvc;

    private ApiTestClient api;
    private TestUser anna;
    private TestUser ben;
    private long conversationId;
    private String messagesUrl;

    @BeforeEach
    void setUp() throws Exception {
        api = new ApiTestClient(mockMvc);
        anna = api.createUser("Anna", "Muster");
        ben = api.createUser("Ben", "Beispiel");
        conversationId = api.connect(anna, ben);
        messagesUrl = "/api/conversations/" + conversationId + "/messages";
    }

    @Test
    void historyIsStoredAndReturnedInOrderForBothUsers() throws Exception {
        api.sendMessage(anna, conversationId, "Hello Ben").andExpect(status().isCreated());
        api.sendMessage(ben, conversationId, "Hello Anna").andExpect(status().isCreated());

        for (TestUser user : new TestUser[] {anna, ben}) {
            api.getAs(user, messagesUrl)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].content").value("Hello Ben"))
                    .andExpect(jsonPath("$[0].senderId").value(anna.id()))
                    .andExpect(jsonPath("$[1].content").value("Hello Anna"));
        }
    }

    @Test
    void outsidersCannotReadWriteOrMarkTheConversation() throws Exception {
        TestUser eve = api.createUser("Eve", "Fremd");

        api.getAs(eve, messagesUrl).andExpect(status().isNotFound());
        api.sendMessage(eve, conversationId, "Hi").andExpect(status().isNotFound());
        api.postAs(eve, "/api/conversations/" + conversationId + "/read").andExpect(status().isNotFound());
        api.getAs(eve, "/api/conversations").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void emptyAndTooLongMessagesAreRejected() throws Exception {
        api.sendMessage(anna, conversationId, "   ").andExpect(status().isBadRequest());
        api.sendMessage(anna, conversationId, "x".repeat(4001)).andExpect(status().isBadRequest());
        api.sendMessage(anna, conversationId, "x".repeat(4000)).andExpect(status().isCreated());
    }

    @Test
    void unreadMessagesAreCountedUntilTheConversationIsRead() throws Exception {
        api.sendMessage(anna, conversationId, "One");
        api.sendMessage(anna, conversationId, "Two");

        api.getAs(ben, "/api/conversations")
                .andExpect(jsonPath("$[0].unreadCount").value(2))
                .andExpect(jsonPath("$[0].lastMessage.content").value("Two"));
        api.getAs(anna, "/api/conversations").andExpect(jsonPath("$[0].unreadCount").value(0));

        api.postAs(ben, "/api/conversations/" + conversationId + "/read").andExpect(status().isNoContent());

        api.getAs(ben, "/api/conversations").andExpect(jsonPath("$[0].unreadCount").value(0));
        api.getAs(ben, "/api/notifications").andExpect(jsonPath("$[0].read").value(true));
    }

    @Test
    void severalMessagesCreateOneNotificationWithoutTheirContent() throws Exception {
        api.sendMessage(anna, conversationId, "Top secret");
        api.sendMessage(anna, conversationId, "Also secret");

        api.getAs(ben, "/api/notifications")
                .andExpect(jsonPath("$[?(@.type == 'MESSAGE')].text").value("New message from Anna Muster"))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void olderMessagesAreLoadedPageByPage() throws Exception {
        for (int i = 1; i <= 51; i++) {
            api.sendMessage(anna, conversationId, "Message " + i);
        }

        String newestPage = body(api.getAs(ben, messagesUrl)
                .andExpect(jsonPath("$.length()").value(50))
                .andExpect(jsonPath("$[0].content").value("Message 2"))
                .andExpect(jsonPath("$[49].content").value("Message 51")));

        api.getAs(ben, messagesUrl + "?before=" + readId(newestPage, "$[0].id"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].content").value("Message 1"));
    }

    @Test
    void mostRecentlyUsedConversationIsListedFirst() throws Exception {
        TestUser clara = api.createUser("Clara", "Neu");
        api.connect(anna, clara);
        api.sendMessage(anna, conversationId, "Hello Ben");

        api.getAs(anna, "/api/conversations")
                .andExpect(jsonPath("$[0].otherParticipants[0].firstName").value("Ben"))
                .andExpect(jsonPath("$[1].otherParticipants[0].firstName").value("Clara"));
    }
}
