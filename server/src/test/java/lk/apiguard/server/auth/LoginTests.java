package lk.apiguard.server.auth;

import static lk.apiguard.server.TestRequests.account;
import static lk.apiguard.server.TestRequests.post;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import lk.apiguard.server.ServerTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MockMvc;

@ServerTest
@ExtendWith(OutputCaptureExtension.class)
class LoginTests {

    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String PASSWORD = "a-long-password";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void givesATokenForOneHour(CapturedOutput log) throws Exception {
        mockMvc.perform(post(REGISTER, account("login@example.com", PASSWORD))).andExpect(status().isCreated());

        String answer = mockMvc.perform(post(LOGIN, account("Login@Example.com", PASSWORD)))
                .andExpect(status().isOk())
                // Exactly these three fields, as in the contract.
                .andExpect(jsonPath("$", aMapWithSize(3)))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andReturn().getResponse().getContentAsString();

        assertThat(log.getAll()).doesNotContain(JsonPath.<String>read(answer, "$.accessToken"), PASSWORD);
    }

    @Test
    void aWrongPasswordAndAnUnknownEmailGiveTheSameAnswer() throws Exception {
        mockMvc.perform(post(REGISTER, account("same@example.com", PASSWORD))).andExpect(status().isCreated());

        String wrongPassword = refusedLogin("same@example.com", "wrong-password");
        String unknownEmail = refusedLogin("nobody@example.com", PASSWORD);
        // BCrypt reads only 72 bytes, so a longer password must not be an error either.
        String longPassword = refusedLogin("same@example.com", "x".repeat(500));

        assertThat(wrongPassword).contains("\"code\":\"BAD_CREDENTIALS\"");
        assertThat(unknownEmail).isEqualTo(wrongPassword);
        assertThat(longPassword).isEqualTo(wrongPassword);
    }

    /** A browser can still have a token from yesterday. It must not stop the user from logging in again. */
    @Test
    void anOldTokenDoesNotStopTheLogin() throws Exception {
        mockMvc.perform(post(REGISTER, account("old-token@example.com", PASSWORD))
                .header("Authorization", "Bearer old-token")).andExpect(status().isCreated());
        mockMvc.perform(post(LOGIN, account("old-token@example.com", PASSWORD))
                .header("Authorization", "Bearer old-token")).andExpect(status().isOk());
    }

    /** BCrypt compares only 72 bytes. This password has exactly 72. */
    @Test
    void refusesExtraLettersAfterTheLongestPassword() throws Exception {
        String longest = "x".repeat(72);
        mockMvc.perform(post(REGISTER, account("longest@example.com", longest))).andExpect(status().isCreated());

        mockMvc.perform(post(LOGIN, account("longest@example.com", longest))).andExpect(status().isOk());
        mockMvc.perform(post(LOGIN, account("longest@example.com", longest + "y")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refusesAHugeBody() throws Exception {
        mockMvc.perform(post(LOGIN, account("huge@example.com", "x".repeat(200_000))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            """
            { "email": "login@example.com" }""",
            """
            { "password": "a-long-password" }""",
            // PostgreSQL cannot search for this character.
            """
            { "email": "zero\\u0000@example.com", "password": "a-long-password" }"""
    })
    void refusesWrongInput(String body) throws Exception {
        mockMvc.perform(post(LOGIN, body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    /** Returns the answer without the request ID, which is always new. */
    private String refusedLogin(String email, String password) throws Exception {
        return mockMvc.perform(post(LOGIN, account(email, password)))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString()
                .replaceAll("\"requestId\":\"[^\"]+\"", "");
    }
}
