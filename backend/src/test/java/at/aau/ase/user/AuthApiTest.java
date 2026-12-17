package at.aau.ase.user;

import at.aau.ase.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Acceptance tests for registration and login through the HTTP API (issue #2).
 * Each test uses its own email address, so tests stay independent of each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerCreatesAccount() throws Exception {
        String email = uniqueEmail();

        register(email, "secret-password")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.firstName").value("Anna"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerRejectsAlreadyUsedEmail() throws Exception {
        String email = uniqueEmail();
        register(email, "secret-password");

        register(email, "another-password")
                .andExpect(status().isConflict());
    }

    @Test
    void registerRejectsInvalidEmail() throws Exception {
        register("not-an-email", "secret-password")
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerRejectsTooShortPassword() throws Exception {
        register(uniqueEmail(), "short")
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsTokenForValidCredentials() throws Exception {
        String email = uniqueEmail();
        register(email, "secret-password");

        login(email, "secret-password")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        String email = uniqueEmail();
        register(email, "secret-password");

        login(email, "wrong-password")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accountRequiresToken() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accountReturnsLoggedInUser() throws Exception {
        String email = uniqueEmail();
        register(email, "secret-password");
        String token = tokenFor(email, "secret-password");

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    private ResultActions register(String email, String password) throws Exception {
        String body = """
                {"email": "%s", "password": "%s", "firstName": "Anna", "lastName": "Muster"}
                """.formatted(email, password);
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        String body = """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String tokenFor(String email, String password) throws Exception {
        String response = login(email, password).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }
}
