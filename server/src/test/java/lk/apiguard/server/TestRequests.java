package lk.apiguard.server;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.MediaType;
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

    /** The body for register and login. */
    public static String account(String email, String password) {
        return """
                { "email": "%s", "password": "%s" }""".formatted(email, password);
    }
}
