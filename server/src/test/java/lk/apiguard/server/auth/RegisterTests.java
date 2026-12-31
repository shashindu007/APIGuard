package lk.apiguard.server.auth;

import static lk.apiguard.server.TestRequests.account;
import static lk.apiguard.server.TestRequests.post;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.jayway.jsonpath.JsonPath;
import lk.apiguard.server.ServerTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@ServerTest
@ExtendWith(OutputCaptureExtension.class)
class RegisterTests {

    private static final String REGISTER = "/api/v1/auth/register";
    private static final String PASSWORD = "a-long-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void createsAnAccountAndSavesOnlyAHash(CapturedOutput log) throws Exception {
        String answer = mockMvc.perform(post(REGISTER, account("Nimal@Example.com", PASSWORD)))
                .andExpect(status().isCreated())
                // Exactly id and email, as in the contract.
                .andExpect(jsonPath("$", aMapWithSize(2)))
                .andExpect(jsonPath("$.email").value("nimal@example.com"))
                .andReturn().getResponse().getContentAsString();

        AppUser saved = appUserRepository.findByEmail("nimal@example.com").orElseThrow();
        assertThat(saved.getId()).isEqualTo(UUID.fromString(JsonPath.read(answer, "$.id")));
        assertThat(saved.getPasswordHash()).startsWith("$2a$10$").doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, saved.getPasswordHash())).isTrue();
        assertThat(log.getAll()).doesNotContain(PASSWORD).doesNotContain("$2a$10$");
    }

    @Test
    void refusesAnEmailThatIsUsedAlsoInCapitalLetters() throws Exception {
        mockMvc.perform(post(REGISTER, account("used@example.com", PASSWORD))).andExpect(status().isCreated());

        mockMvc.perform(post(REGISTER, account("USED@example.com", "another-password")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    /** Both requests can see a free email. Then the database must decide, and nobody may get a 500. */
    @Test
    void twoRequestsAtTheSameMomentCreateOnlyOneAccount(CapturedOutput log) throws Exception {
        Callable<Integer> register = () -> mockMvc.perform(post(REGISTER, account("race@example.com", PASSWORD)))
                .andReturn().getResponse().getStatus();

        List<Integer> statuses;
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            statuses = threads.invokeAll(List.of(register, register)).stream().map(Future::resultNow).toList();
        }

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        assertThat(log.getAll()).doesNotContain("race@example.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            """
            { "email": "wrong@example.com" }""",
            """
            { "password": "a-long-password" }""",
            """
            { "email": "not-an-email", "password": "a-long-password" }""",
            // PostgreSQL cannot save this character.
            """
            { "email": "zero\\u0000@example.com", "password": "a-long-password" }""",
            """
            { "email": "wrong@example.com", "password": "9-letters" }"""
    })
    void refusesWrongInput(String body) throws Exception {
        mockMvc.perform(post(REGISTER, body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());

        assertThat(appUserRepository.existsByEmail("wrong@example.com")).isFalse();
    }

    /** One of these letters needs 3 bytes, so 24 letters are 72 bytes. */
    @Test
    void countsTheBytesOfThePasswordAndNotTheLetters(CapturedOutput log) throws Exception {
        mockMvc.perform(post(REGISTER, account("sinhala@example.com", "අ".repeat(24))))
                .andExpect(status().isCreated());
        mockMvc.perform(post(REGISTER, account("sinhala2@example.com", "අ".repeat(25))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));

        assertThat(log.getAll()).doesNotContain("අ");
    }

    /** In lower case, this letter becomes two. A column with a fixed length would give a 500 here. */
    @Test
    void acceptsAnEmailThatGetsLongerInLowerCase() throws Exception {
        String domain = "a".repeat(63) + "." + "b".repeat(63) + "." + "c".repeat(57) + ".com";
        String email = "İ".repeat(64) + "@" + domain;
        assertThat(email).hasSize(254);

        mockMvc.perform(post(REGISTER, account(email, PASSWORD))).andExpect(status().isCreated());
        mockMvc.perform(post(REGISTER, account("x" + email, PASSWORD))).andExpect(status().isBadRequest());
    }
}
