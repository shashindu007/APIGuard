package lk.apiguard.clinic.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** The secret key of our login tokens. The encoder signs with it, and the decoder checks with it. */
@Configuration
public class JwtConfig {

    private static final int MIN_SECRET_BYTES = 32;

    /** Never put the secret itself in this message, because it is written to the log. */
    private static final String BAD_SECRET =
            "CLINIC_JWT_SECRET must be at least 32 random bytes in Base64. Make one with: openssl rand -base64 32";

    /** Without a good secret the app does not start. A weak one would let anybody make tokens. */
    @Bean
    SecretKey jwtKey(@Value("${clinic.jwt-secret}") String base64Secret) {
        byte[] secret;
        try {
            secret = Base64.getDecoder().decode(base64Secret);
        } catch (IllegalArgumentException notBase64) {
            throw new IllegalStateException(BAD_SECRET);
        }
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(BAD_SECRET);
        }
        return new SecretKeySpec(secret, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return NimbusJwtEncoder.withSecretKey(jwtKey).build();
    }

    /** Checks the signature and the end time of every token. */
    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtKey) {
        return NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
