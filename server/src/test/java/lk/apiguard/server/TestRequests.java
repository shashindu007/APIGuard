package lk.apiguard.server;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

public final class TestRequests {

    private static final AtomicInteger LAST_ADDRESS = new AtomicInteger();

    private TestRequests() {
    }

    /** Every request comes from a new address, so the limits for one address do not stop the other tests. */
    public static MockHttpServletRequestBuilder post(String path, String json) {
        return postFrom(newAddress(), path, json);
    }

    public static MockHttpServletRequestBuilder postFrom(String address, String path, String json) {
        return MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json)
                .with(request -> {
                    request.setRemoteAddr(address);
                    return request;
                });
    }

    /** For example "10.0.0.7". */
    public static String newAddress() {
        int number = LAST_ADDRESS.incrementAndGet();
        return "10.0." + number / 250 + "." + number % 250;
    }

    /** Creates an account, logs in, and returns the token. */
    public static String tokenOfNewUser(MockMvc mockMvc, String email) throws Exception {
        String account = account(email, "a-long-password");
        mockMvc.perform(post("/api/v1/auth/register", account)).andExpect(status().isCreated());
        String answer = mockMvc.perform(post("/api/v1/auth/login", account)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(answer, "$.accessToken");
    }

    /** The body for register and login. */
    public static String account(String email, String password) {
        return """
                { "email": "%s", "password": "%s" }""".formatted(email, password);
    }
}
