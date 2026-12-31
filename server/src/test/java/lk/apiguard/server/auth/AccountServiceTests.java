package lk.apiguard.server.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;

/** A unit test with a false database, because a real one does not fail when we want it to. */
class AccountServiceTests {

    private final AppUserRepository database = mock();
    private final PasswordEncoder passwordEncoder = mock();
    private final TokenService tokenService = mock();

    @Test
    void aDatabaseErrorDoesNotCountAsAWrongPassword() {
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(passwordEncoder.matches("a-long-password", "hash")).thenReturn(true);
        LoginResponse token = new LoginResponse("token", "Bearer", 3600);
        when(tokenService.createFor(any())).thenReturn(token);
        AccountService service = new AccountService(database, passwordEncoder, tokenService, Clock.systemUTC());
        LoginRequest request = new LoginRequest("nimal@example.com", "a-long-password");

        when(database.findByEmail(any())).thenThrow(new DataAccessResourceFailureException("no answer"));
        for (int i = 0; i < 6; i++) {
            assertThatExceptionOfType(DataAccessResourceFailureException.class)
                    .isThrownBy(() -> service.login(request, "10.0.0.1"));
        }

        AppUser user = new AppUser("nimal@example.com", "hash", Instant.now());
        doReturn(Optional.of(user)).when(database).findByEmail(any());
        assertThat(service.login(request, "10.0.0.1")).isEqualTo(token);
    }
}
