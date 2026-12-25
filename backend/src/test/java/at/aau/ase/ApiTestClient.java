package at.aau.ase;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Helper for acceptance tests that act as different logged-in users through the HTTP API.
 */
public class ApiTestClient {

    private final MockMvc mockMvc;

    public ApiTestClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    /** Logged-in test user. */
    public record TestUser(long id, String token) {
    }

    /** Registers a user with a unique email address and logs in. */
    public TestUser createUser(String firstName, String lastName) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String account = body(mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "secret-password", "firstName": "%s", "lastName": "%s"}
                        """.formatted(email, firstName, lastName))));
        String login = body(mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "secret-password"}
                        """.formatted(email))));
        return new TestUser(readId(account, "$.id"), JsonPath.read(login, "$.accessToken"));
    }

    public ResultActions getAs(TestUser user, String url) throws Exception {
        return perform(user, get(url));
    }

    public ResultActions postAs(TestUser user, String url) throws Exception {
        return perform(user, post(url));
    }

    public ResultActions postAs(TestUser user, String url, String json) throws Exception {
        return perform(user, post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions deleteAs(TestUser user, String url) throws Exception {
        return perform(user, delete(url));
    }

    /** Sends a contact request. */
    public ResultActions requestContact(TestUser from, TestUser to) throws Exception {
        return postAs(from, "/api/contacts", "{\"userId\": %d}".formatted(to.id()));
    }

    /** Makes both users contacts and returns the id of their conversation. */
    public long connect(TestUser first, TestUser second) throws Exception {
        long contactId = readId(body(requestContact(first, second)), "$.id");
        return readId(body(postAs(second, "/api/contacts/" + contactId + "/accept")), "$.conversationId");
    }

    public ResultActions sendMessage(TestUser sender, long conversationId, String content) throws Exception {
        return postAs(sender, "/api/conversations/" + conversationId + "/messages",
                "{\"content\": \"%s\"}".formatted(content));
    }

    /** Reads a numeric id, which JsonPath returns as Integer or Long depending on its size. */
    public static long readId(String json, String path) {
        return JsonPath.<Number>read(json, path).longValue();
    }

    public static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private ResultActions perform(TestUser user, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + user.token()));
    }
}
