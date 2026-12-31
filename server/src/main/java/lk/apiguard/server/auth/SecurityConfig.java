package lk.apiguard.server.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

/** Everything is locked. Only the paths in this class are open without login. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        // The web app uses it to wake the free server.
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        // If this were locked, other errors on a public page would turn into a 401.
                        .requestMatchers("/error").permitAll()
                        // A forgotten endpoint is locked, not open.
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                // The server remembers nobody: every request brings its own token.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // CSRF attacks need cookies, which browsers send by themselves. We use a header.
                .csrf(AbstractHttpConfigurer::disable)
                // There is no session to end. Spring would open /logout without login.
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }
}
