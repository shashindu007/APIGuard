package lk.apiguard.server.auth;

import static lk.apiguard.server.TestRequests.tokenOfNewUser;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import lk.apiguard.server.ServerTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@ServerTest
class MeTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private SecretKey jwtKey;

    @Test
    void everyUserSeesOnlyTheirOwnAccount() throws Exception {
        String tokenOfNimal = tokenOfNewUser(mockMvc, "me-nimal@example.com");
        String tokenOfKamala = tokenOfNewUser(mockMvc, "me-kamala@example.com");

        me(tokenOfNimal).andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(2)))
                .andExpect(jsonPath("$.id").value(idOf("me-nimal@example.com").toString()))
                .andExpect(jsonPath("$.email").value("me-nimal@example.com"));
        me(tokenOfKamala).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me-kamala@example.com"));
    }

    @Test
    void theTokenOfADeletedUserStopsWorkingAtOnce() throws Exception {
        String token = tokenOfNewUser(mockMvc, "me-deleted@example.com");
        me(token).andExpect(status().isOk());

        appUserRepository.deleteById(idOf("me-deleted@example.com"));

        expectNoLogin(token);
    }

    /** The first check proves that the token is good. Then each test token has exactly one mistake. */
    @Test
    void refusesEveryTokenThatIsNotOurs() throws Exception {
        tokenOfNewUser(mockMvc, "me-token@example.com");
        UUID user = idOf("me-token@example.com");
        Instant soon = Instant.now().plusSeconds(600);
        SecretKey attackerKey = new SecretKeySpec(new byte[32], "HmacSHA256");
        me(token(jwtKey, "apiguard", user, soon)).andExpect(status().isOk());

        expectNoLogin(token(attackerKey, "apiguard", user, soon));
        expectNoLogin(token(jwtKey, "another-app", user, soon));
        expectNoLogin(token(jwtKey, "apiguard", user, Instant.now().minusSeconds(600)));
        expectNoLogin(token(jwtKey, "apiguard", UUID.randomUUID(), soon));
        expectNoLogin("not-a-token");
    }

    @Test
    void withLoginAnUnknownPathIsNotFound() throws Exception {
        String token = tokenOfNewUser(mockMvc, "me-unknown-path@example.com");

        mockMvc.perform(get("/api/v1/no-such-page").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private ResultActions me(String token) throws Exception {
        return mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + token));
    }

    private void expectNoLogin(String token) throws Exception {
        me(token).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    private UUID idOf(String email) {
        return appUserRepository.findByEmail(email).orElseThrow().getId();
    }

    private static String token(SecretKey key, String issuer, UUID user, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.toString())
                .issuedAt(expiresAt.minusSeconds(3600))
                .expiresAt(expiresAt)
                .build();
        return NimbusJwtEncoder.withSecretKey(key).build()
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
