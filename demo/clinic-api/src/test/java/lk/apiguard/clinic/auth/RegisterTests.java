package lk.apiguard.clinic.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import lk.apiguard.clinic.user.Role;
import lk.apiguard.clinic.user.User;
import lk.apiguard.clinic.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class RegisterTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void createsAPatientAndNeverSendsThePassword() throws Exception {
        register("""
                { "email": "Nimal@Example.com", "password": "a-long-password", "name": "Nimal" }""")
                .andExpect(status().isCreated())
                // Exactly these four fields, so no password and no hash.
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("nimal@example.com"))
                .andExpect(jsonPath("$.name").value("Nimal"))
                .andExpect(jsonPath("$.role").value("PATIENT"));

        User saved = findByEmail("nimal@example.com");
        assertThat(saved.getPasswordHash()).isNotEqualTo("a-long-password");
        assertThat(passwordEncoder.matches("a-long-password", saved.getPasswordHash())).isTrue();
    }

    @Test
    void nobodyCanRegisterAsAdmin() throws Exception {
        register("""
                { "email": "sly@example.com", "password": "a-long-password", "name": "Sly", "role": "ADMIN" }""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PATIENT"));

        assertThat(findByEmail("sly@example.com").getRole()).isEqualTo(Role.PATIENT);
    }

    @Test
    void refusesAnEmailThatIsAlreadyUsedAlsoWithOtherCapitals() throws Exception {
        register("""
                { "email": "Patient.A@Example.com", "password": "a-long-password", "name": "Copy" }""")
                .andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "not json",
            """
            { "email": "not-an-email", "password": "a-long-password", "name": "Nimal" }""",
            """
            { "email": "bad@example.com", "password": "too-short", "name": "Nimal" }""",
            """
            { "email": "bad@example.com", "password": "a-long-password", "name": " " }"""
    })
    void refusesWrongInput(String body) throws Exception {
        register(body).andExpect(status().isBadRequest());
    }

    /** One Sinhala letter needs 3 bytes: 24 letters are exactly 72 bytes, and 25 are too many. */
    @Test
    void countsThePasswordInBytes() throws Exception {
        register(sinhalaPassword("fits@example.com", 24)).andExpect(status().isCreated());
        register(sinhalaPassword("too.long@example.com", 25)).andExpect(status().isBadRequest());
    }

    @Test
    void aRefusedPasswordIsNotInTheAnswerAndNotInTheLog(CapturedOutput log) throws Exception {
        String answer = register("""
                { "email": "nimal@example.com", "password": "Secret-9x", "name": "Nimal" }""")
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertThat(answer).doesNotContain("Secret-9x");
        assertThat(log.getAll()).doesNotContain("Secret-9x");
    }

    private ResultActions register(String body) throws Exception {
        return mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private User findByEmail(String email) {
        return userRepository.findAll().stream()
                .filter(user -> user.getEmail().equals(email))
                .findFirst().orElseThrow();
    }

    private static String sinhalaPassword(String email, int letters) {
        return """
                { "email": "%s", "password": "%s", "name": "Nimal" }""".formatted(email, "අ".repeat(letters));
    }
}
