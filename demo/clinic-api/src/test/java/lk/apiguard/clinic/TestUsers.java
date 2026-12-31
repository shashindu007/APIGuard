package lk.apiguard.clinic;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Sends a request as one of the seed users, without the password step. LoginTests checks the real login. */
public final class TestUsers {

    private TestUsers() {
    }

    public static RequestPostProcessor admin() {
        return userWithId("1");
    }

    public static RequestPostProcessor patientA() {
        return userWithId("2");
    }

    public static RequestPostProcessor patientB() {
        return userWithId("3");
    }

    private static RequestPostProcessor userWithId(String id) {
        return jwt().jwt(token -> token.subject(id));
    }
}
