package lk.apiguard.clinic.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Everything is locked. Only the paths in this class are open without login. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/auth/register", "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/doctors").permitAll()
                        // APIGuard must be able to read the OpenAPI file.
                        .requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**",
                                "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // If this were locked, a 400 or 500 on a public page would turn into a 401.
                        .requestMatchers("/error").permitAll()
                        // A forgotten endpoint is locked, not open.
                        .anyRequest().authenticated())
                // Reads "Authorization: Bearer ..." and answers 401 when the token is missing or wrong.
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                // The server remembers nobody: every request brings its own token.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // CSRF attacks need cookies, which browsers send by themselves. We use a header.
                .csrf(AbstractHttpConfigurer::disable)
                // There is no session to end. Spring would open /logout without login.
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    /** BCrypt is slow on purpose, so guessing many passwords takes very long. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
