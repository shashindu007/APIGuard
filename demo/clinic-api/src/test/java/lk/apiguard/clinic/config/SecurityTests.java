package lk.apiguard.clinic.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTests {

    /** No controller has this path. 401 means "locked", and 404 means "the token was accepted". */
    private static final String UNKNOWN_PAGE = "/no-such-page";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SecretKey jwtKey;

    @ParameterizedTest
    @ValueSource(strings = {"/doctors", "/v3/api-docs", "/v3/api-docs.yaml", "/swagger-ui/index.html"})
    void publicPagesNeedNoLogin(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    void everythingElseNeedsLogin() throws Exception {
        mockMvc.perform(get(UNKNOWN_PAGE)).andExpect(status().isUnauthorized());
        // Only GET is public here.
        mockMvc.perform(post("/doctors")).andExpect(status().isUnauthorized());
        // Spring Security opens this page if we do not turn it off.
        mockMvc.perform(post("/logout")).andExpect(status().isUnauthorized());
    }

    /** Without this test, the three tests below would also pass if every token were refused. */
    @Test
    void acceptsAGoodToken() throws Exception {
        String token = token(jwtKey, JwtConfig.ISSUER, Instant.now().plusSeconds(600));

        mockMvc.perform(get(UNKNOWN_PAGE).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void refusesATokenFromAnotherKey() throws Exception {
        SecretKey attackerKey = new SecretKeySpec(new byte[32], "HmacSHA256");
        String token = token(attackerKey, JwtConfig.ISSUER, Instant.now().plusSeconds(600));

        mockMvc.perform(get(UNKNOWN_PAGE).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refusesAnExpiredToken() throws Exception {
        String token = token(jwtKey, JwtConfig.ISSUER, Instant.now().minusSeconds(600));

        mockMvc.perform(get(UNKNOWN_PAGE).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    /** After a restart, the same user ID can belong to another person. */
    @Test
    void refusesATokenFromBeforeARestart() throws Exception {
        String token = token(jwtKey, "clinic-api-from-an-earlier-start", Instant.now().plusSeconds(600));

        mockMvc.perform(get(UNKNOWN_PAGE).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private static String token(SecretKey key, String issuer, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("2")
                .issuedAt(expiresAt.minusSeconds(3600))
                .expiresAt(expiresAt)
                .build();
        return NimbusJwtEncoder.withSecretKey(key).build()
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
