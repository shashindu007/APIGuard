package lk.apiguard.clinic.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Uses a real port, because MockMvc never opens the /error page. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class ErrorPageTests {

    @Autowired
    private RestTestClient client;

    /** Spring Security refuses ";" in a path. If /error is locked, this 400 turns into a 401. */
    @Test
    void aBadRequestIsNotShownAsMissingLogin() {
        client.get().uri("/doctors;x=1").exchange().expectStatus().isBadRequest();
    }
}
