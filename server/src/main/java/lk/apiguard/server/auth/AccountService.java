package lk.apiguard.server.auth;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;

import lk.apiguard.server.common.ApiException;
import lk.apiguard.server.common.ErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    /** The limit of BCrypt. It counts bytes, and one Sinhala letter needs 3. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AccountService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public UserResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw ApiException.wrongField("password", "must have at most 72 bytes. Some letters need more than one");
        }
        String email = lowerCase(request.email());
        if (appUserRepository.existsByEmail(email)) {
            throw new ApiException(ErrorCode.EMAIL_TAKEN);
        }
        AppUser user = new AppUser(email, passwordEncoder.encode(request.password()), clock.instant());
        try {
            return UserResponse.from(appUserRepository.save(user));
        } catch (DataIntegrityViolationException sameEmailAtTheSameMoment) {
            // Both requests saw a free email above. The unique rule of the table lets only one of them win.
            throw new ApiException(ErrorCode.EMAIL_TAKEN);
        }
    }

    private static String lowerCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
