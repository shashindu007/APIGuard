package lk.apiguard.server.auth;

import static lk.apiguard.server.TestRequests.account;
import static lk.apiguard.server.TestRequests.newAddress;
import static lk.apiguard.server.TestRequests.postFrom;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import lk.apiguard.server.ServerTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

@ServerTest
class LimitTests {

    private static final String PASSWORD = "a-long-password";

    private final String address = newAddress();

    @Autowired
    private MockMvc mockMvc;

    @Test
    void afterFiveWrongPasswordsEvenTheRightOneIsRefused() throws Exception {
        register(address, "limit@example.com");
        for (int i = 0; i < 5; i++) {
            assertThat(login(address, "limit@example.com", "wrong-password").getStatus()).isEqualTo(401);
        }

        MockHttpServletResponse sixth = login(address, "limit@example.com", PASSWORD);

        assertThat(sixth.getStatus()).isEqualTo(429);
        assertThat(sixth.getContentAsString()).contains("\"code\":\"TOO_MANY_REQUESTS\"");
        assertThat(Integer.parseInt(sixth.getHeader("Retry-After"))).isBetween(1, 15 * 60 + 1);
        // The real owner at another address is not locked out, and other emails still work here.
        assertThat(login(newAddress(), "limit@example.com", PASSWORD).getStatus()).isEqualTo(200);
        assertThat(login(address, "limit-other@example.com", PASSWORD).getStatus()).isEqualTo(401);
    }

    /** If only real accounts had a limit, the 429 would tell who has an account. */
    @Test
    void anUnknownEmailHasTheSameLimit() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(login(address, "limit-nobody@example.com", PASSWORD).getStatus()).isEqualTo(401);
        }
        assertThat(login(address, "limit-nobody@example.com", PASSWORD).getStatus()).isEqualTo(429);
    }

    @Test
    void rightPasswordsDoNotCount() throws Exception {
        register(address, "limit-right@example.com");

        for (int i = 0; i < 7; i++) {
            assertThat(login(address, "limit-right@example.com", PASSWORD).getStatus()).isEqualTo(200);
        }
    }

    @Test
    void manyRequestsAtTheSameMomentCannotGetMoreThanFiveTries() throws Exception {
        Callable<Integer> wrongLogin = () ->
                login(address, "limit-parallel@example.com", "wrong-password").getStatus();

        List<Integer> statuses;
        try (ExecutorService threads = Executors.newFixedThreadPool(12)) {
            statuses = threads.invokeAll(Collections.nCopies(12, wrongLogin)).stream().map(Future::resultNow).toList();
        }

        assertThat(Collections.frequency(statuses, 401)).isEqualTo(5);
        assertThat(Collections.frequency(statuses, 429)).isEqualTo(7);
    }

    @Test
    void oneAddressCanCreateOnlyFiveAccounts() throws Exception {
        for (int i = 1; i <= 5; i++) {
            assertThat(register(address, "limit-new" + i + "@example.com")).isEqualTo(201);
            // No new account, so this does not count.
            assertThat(register(address, "limit-new1@example.com")).isEqualTo(i < 5 ? 409 : 429);
        }

        assertThat(register(address, "limit-new6@example.com")).isEqualTo(429);
        assertThat(register(newAddress(), "limit-new6@example.com")).isEqualTo(201);
    }

    private int register(String from, String email) throws Exception {
        return mockMvc.perform(postFrom(from, "/api/v1/auth/register", account(email, PASSWORD)))
                .andReturn().getResponse().getStatus();
    }

    private MockHttpServletResponse login(String from, String email, String password) throws Exception {
        return mockMvc.perform(postFrom(from, "/api/v1/auth/login", account(email, password)))
                .andReturn().getResponse();
    }
}
