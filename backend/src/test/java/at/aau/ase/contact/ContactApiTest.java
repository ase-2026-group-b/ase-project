package at.aau.ase.contact;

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

import java.util.UUID;

import static at.aau.ase.ApiTestClient.body;
import static at.aau.ase.ApiTestClient.readId;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceptance tests for the user search and contact requests through the HTTP API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ContactApiTest {

    @Autowired
    private MockMvc mockMvc;

    private ApiTestClient api;
    private TestUser anna;
    private TestUser ben;

    @BeforeEach
    void setUp() throws Exception {
        api = new ApiTestClient(mockMvc);
        anna = api.createUser("Anna", "Muster");
        ben = api.createUser("Ben", "Beispiel");
    }

    @Test
    void contactsRequireToken() throws Exception {
        mockMvc.perform(get("/api/contacts")).andExpect(status().isUnauthorized());
    }

    @Test
    void searchFindsOtherUsersByFullNameWithoutEmail() throws Exception {
        // the unique last name keeps the result independent of other tests
        String lastName = "L" + UUID.randomUUID();
        TestUser clara = api.createUser("Clara", lastName);

        api.getAs(anna, "/api/users?query=clara " + lastName)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(clara.id()))
                .andExpect(jsonPath("$[0].email").doesNotExist());
        api.getAs(clara, "/api/users?query=" + lastName)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void searchTreatsWildcardsAsNormalCharacters() throws Exception {
        api.getAs(anna, "/api/users?query=__")
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void requestIsShownToBothUsersAndNotifiesTheAddressee() throws Exception {
        long contactId = readId(body(api.requestContact(anna, ben).andExpect(status().isCreated())), "$.id");

        api.getAs(anna, "/api/contacts")
                .andExpect(jsonPath("$[0].incoming").value(false))
                .andExpect(jsonPath("$[0].person.firstName").value("Ben"));
        api.getAs(ben, "/api/contacts")
                .andExpect(jsonPath("$[0].incoming").value(true))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].person.firstName").value("Anna"));
        api.getAs(ben, "/api/notifications")
                .andExpect(jsonPath("$[0].type").value("CONNECTION_REQUEST"))
                .andExpect(jsonPath("$[0].text").value("Anna Muster wants to connect with you"))
                .andExpect(jsonPath("$[0].referenceId").value(contactId));
    }

    @Test
    void pendingRequestDoesNotOpenAConversation() throws Exception {
        api.requestContact(anna, ben);

        api.getAs(anna, "/api/conversations").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void acceptedRequestOpensAConversationAndNotifiesTheRequester() throws Exception {
        api.connect(anna, ben);

        api.getAs(anna, "/api/conversations").andExpect(jsonPath("$[0].otherParticipants[0].firstName").value("Ben"));
        api.getAs(ben, "/api/conversations").andExpect(jsonPath("$[0].otherParticipants[0].firstName").value("Anna"));
        api.getAs(anna, "/api/notifications").andExpect(jsonPath("$[0].type").value("CONNECTION_ACCEPTED"));
        api.getAs(ben, "/api/notifications").andExpect(jsonPath("$[0].read").value(true));
    }

    @Test
    void requestCanOnlyBeAcceptedOnceAndOnlyByTheAddressee() throws Exception {
        String acceptUrl = "/api/contacts/" + readId(body(api.requestContact(anna, ben)), "$.id") + "/accept";

        api.postAs(anna, acceptUrl).andExpect(status().isNotFound());
        api.postAs(ben, acceptUrl).andExpect(status().isOk());
        api.postAs(ben, acceptUrl).andExpect(status().isNotFound());
    }

    @Test
    void duplicateRequestIsRejectedInBothDirections() throws Exception {
        api.requestContact(anna, ben);

        api.requestContact(anna, ben).andExpect(status().isConflict());
        api.requestContact(ben, anna).andExpect(status().isConflict());
    }

    @Test
    void requestToYourselfOrToUnknownUserIsRejected() throws Exception {
        api.requestContact(anna, anna).andExpect(status().isBadRequest());
        api.postAs(anna, "/api/contacts", "{\"userId\": 999999999}").andExpect(status().isNotFound());
        api.postAs(anna, "/api/contacts", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void declinedRequestDisappearsAndCanBeSentAgain() throws Exception {
        long contactId = readId(body(api.requestContact(anna, ben)), "$.id");

        api.deleteAs(ben, "/api/contacts/" + contactId).andExpect(status().isNoContent());

        api.getAs(anna, "/api/contacts").andExpect(jsonPath("$.length()").value(0));
        api.requestContact(anna, ben).andExpect(status().isCreated());
    }

    @Test
    void requestCannotBeDeletedByOthersOrAfterItWasAccepted() throws Exception {
        TestUser eve = api.createUser("Eve", "Fremd");
        String url = "/api/contacts/" + readId(body(api.requestContact(anna, ben)), "$.id");

        api.deleteAs(eve, url).andExpect(status().isNotFound());
        api.postAs(ben, url + "/accept");
        api.deleteAs(ben, url).andExpect(status().isNotFound());
    }
}
