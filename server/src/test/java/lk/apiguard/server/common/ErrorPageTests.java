package lk.apiguard.server.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import lk.apiguard.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/** Needs a real Tomcat, because MockMvc never opens the error page. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class ErrorPageTests {

    @LocalServerPort
    private int port;

    /** The firewall of Spring Security refuses ";" in an address before our controllers run. */
    @Test
    void errorsOutsideOurControllersHaveTheSameFormat() throws Exception {
        HttpResponse<String> answer = open("/api/v1/me;x=1");

        assertThat(answer.statusCode()).isEqualTo(400);
        assertThat(answer.headers().firstValue("Content-Type")).contains("application/problem+json");
        assertThat(answer.body()).contains("\"code\":\"VALIDATION_FAILED\"", "\"requestId\":\"");
    }

    @Test
    void theErrorPageItselfIsNotAnError() throws Exception {
        assertThat(open("/error").statusCode()).isEqualTo(404);
    }

    private HttpResponse<String> open(String path) throws Exception {
        URI address = URI.create("http://127.0.0.1:" + port + path);
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(address).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
