package at.aau.ase.notification;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceptance tests for notifications, especially that they stay private to the recipient.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class NotificationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationService notificationService;

    private ApiTestClient api;
    private TestUser applicant;
    private TestUser other;

    @BeforeEach
    void setUp() throws Exception {
        api = new ApiTestClient(mockMvc);
        applicant = api.createUser("Anna", "Muster");
        other = api.createUser("Ben", "Beispiel");
        // stands in for the application feature, which does not exist yet
        notificationService.notifyUser(applicant.id(), NotificationType.APPLICATION_STATUS_CHANGED,
                "Your application was accepted", 7L);
    }

    @Test
    void applicationStatusChangeIsVisibleOnlyToTheApplicant() throws Exception {
        api.getAs(applicant, "/api/notifications")
                .andExpect(jsonPath("$[0].type").value("APPLICATION_STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].text").value("Your application was accepted"));
        api.getAs(other, "/api/notifications").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void onlyTheRecipientCanMarkANotificationAsRead() throws Exception {
        String url = "/api/notifications/"
                + readId(body(api.getAs(applicant, "/api/notifications")), "$[0].id") + "/read";

        api.postAs(other, url);
        api.getAs(applicant, "/api/notifications").andExpect(jsonPath("$[0].read").value(false));

        api.postAs(applicant, url).andExpect(status().isNoContent());
        api.getAs(applicant, "/api/notifications").andExpect(jsonPath("$[0].read").value(true));
    }

    @Test
    void allNotificationsCanBeMarkedAsRead() throws Exception {
        api.requestContact(other, applicant);

        api.postAs(applicant, "/api/notifications/read-all").andExpect(status().isNoContent());

        api.getAs(applicant, "/api/notifications")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].read").value(true))
                .andExpect(jsonPath("$[1].read").value(true));
    }
}
