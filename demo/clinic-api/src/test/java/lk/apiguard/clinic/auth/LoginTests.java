package lk.apiguard.clinic.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class LoginTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtDecoder jwtDecoder;

    @ParameterizedTest
    @CsvSource({
            "admin@example.com,     Clinic-Admin-2027, 1",
            "patient.a@example.com, Patient-A-2027,    2",
            "patient.b@example.com, Patient-B-2027,    3",
            "Patient.B@Example.com, Patient-B-2027,    3"
    })
    void aSeedUserGetsATokenWithTheirOwnId(String email, String password, String userId) throws Exception {
        Jwt token = jwtDecoder.decode(tokenOf(email, password));

        assertThat(token.getSubject()).isEqualTo(userId);
        assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(Duration.ofMinutes(60));
        // Nothing private is inside, because anybody can read a JWT.
        assertThat(token.getClaims()).containsOnlyKeys("iss", "sub", "iat", "exp");
    }

    @Test
    void aWrongPasswordAndAnUnknownEmailGiveTheSameAnswer() throws Exception {
        String wrongPassword = refusedLogin("patient.a@example.com", "Patient-B-2027");
        String unknownEmail = refusedLogin("nobody@example.com", "Patient-A-2027");

        assertThat(wrongPassword).isEqualTo(unknownEmail);
    }

    /** BCrypt refuses to hash more than 72 bytes. At login this must be a normal 401, not a 500. */
    @Test
    void aVeryLongPasswordIsJustWrong() throws Exception {
        refusedLogin("patient.a@example.com", "x".repeat(500));
    }

    @Test
    void aMissingPasswordIsABadRequest() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"email\": \"patient.a@example.com\" }"))
                .andExpect(status().isBadRequest());
    }

    /** No controller has this path: 401 means "locked", and 404 means "the token was accepted". */
    @Test
    void theTokenOpensALockedPage() throws Exception {
        String token = tokenOf("patient.a@example.com", "Patient-A-2027");

        mockMvc.perform(get("/no-such-page")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/no-such-page").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void passwordsAndTokensAreNotInTheLog(CapturedOutput log) throws Exception {
        String token = tokenOf("patient.a@example.com", "Patient-A-2027");
        refusedLogin("patient.a@example.com", "Wrong-Password-1");

        assertThat(log.getAll()).doesNotContain(token, "Patient-A-2027", "Wrong-Password-1");
    }

    private String tokenOf(String email, String password) throws Exception {
        String answer = login(email, password)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(1)))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(answer, "$.token");
    }

    private String refusedLogin(String email, String password) throws Exception {
        return login(email, password)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "%s", "password": "%s" }""".formatted(email, password)));
    }
}
