package lk.apiguard.server.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JwtConfigTests {

    /** The third one is good Base64, but it has only 31 bytes. */
    @ParameterizedTest
    @ValueSource(strings = {"", "change-me", "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MA=="})
    void aWeakSecretStopsTheStartAndIsNotShown(String secret) {
        assertThatIllegalStateException().isThrownBy(() -> new JwtConfig().jwtKey(secret))
                .withMessage("APIGUARD_JWT_SECRET must be at least 32 random bytes in Base64. "
                        + "Make one with: openssl rand -base64 32")
                .withNoCause();
    }

    @Test
    void acceptsASecretWith32Bytes() {
        String secret = Base64.getEncoder().encodeToString(new byte[32]);

        assertThat(new JwtConfig().jwtKey(secret).getEncoded()).hasSize(32);
    }
}
