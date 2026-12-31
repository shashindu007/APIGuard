package lk.apiguard.server.auth;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** The secret key of our login tokens. The encoder signs with it, and the decoder checks with it. */
@Configuration
public class JwtConfig {

    static final String ISSUER = "apiguard";

    private static final int MIN_SECRET_BYTES = 32;

    /** Never put the secret itself in this message, because it is written to the log. */
    private static final String BAD_SECRET =
            "APIGUARD_JWT_SECRET must be at least 32 random bytes in Base64. Make one with: openssl rand -base64 32";

    /** Without a good secret the server does not start. A weak one would let anybody make tokens. */
    @Bean
    SecretKey jwtKey(@Value("${apiguard.jwt-secret}") String base64Secret) {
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

    /** Checks the signature, the end time and the issuer of every token, and that the user still exists. */
    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtKey, AppUserRepository appUserRepository) {
        // Without this check, the token of a deleted user would work until it expires.
        OAuth2TokenValidator<Jwt> userExists = token -> appUserRepository.existsById(CurrentUser.idOf(token))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER), userExists));
        return decoder;
    }
}
