package lk.apiguard.clinic.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JwtConfigTests {

    private final JwtConfig jwtConfig = new JwtConfig();

    @Test
    void acceptsASecretOf32Bytes() {
        String secret = Base64.getEncoder().encodeToString(new byte[32]);

        assertThat(jwtConfig.jwtKey(secret).getEncoded()).hasSize(32);
    }

    /** "change-me" is the value in .env.example, and "c2hvcnQ=" is Base64 for "short". */
    @ParameterizedTest
    @ValueSource(strings = {"", "change-me", "c2hvcnQ="})
    void refusesAMissingOrWeakSecret(String secret) {
        assertThatThrownBy(() -> jwtConfig.jwtKey(secret))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("CLINIC_JWT_SECRET must be at least 32 random bytes in Base64. "
                        + "Make one with: openssl rand -base64 32");
    }
}
