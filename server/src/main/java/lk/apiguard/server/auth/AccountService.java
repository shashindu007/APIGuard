package lk.apiguard.server.auth;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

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
    private final TokenService tokenService;
    private final Clock clock;

    /** Limits from CLAUDE.md, section 10. */
    private final AttemptLimiter wrongPasswords;
    private final AttemptLimiter newAccounts;

    /** We check this hash when nobody has the email. */
    private final String hashForUnknownEmail;

    public AccountService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder,
            TokenService tokenService, Clock clock) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.clock = clock;
        this.wrongPasswords = new AttemptLimiter(5, Duration.ofMinutes(15), clock);
        this.newAccounts = new AttemptLimiter(5, Duration.ofHours(1), clock);
        this.hashForUnknownEmail = passwordEncoder.encode("nobody has this password");
    }

    /** "address" is the IP address of the visitor. Only a request that creates an account counts for the limit. */
    public UserResponse register(RegisterRequest request, String address) {
        newAccounts.take(address);
        try {
            return createAccount(request);
        } catch (RuntimeException noNewAccount) {
            newAccounts.giveBack(address);
            throw noNewAccount;
        }
    }

    private UserResponse createAccount(RegisterRequest request) {
        if (isTooLong(request.password())) {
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

    /** An unknown email and a wrong password give the same answer, so login does not tell who has an account. */
    public LoginResponse login(LoginRequest request, String address) {
        String email = lowerCase(request.email());
        // Both together: with only the email, anybody could lock another person out.
        String limitKey = address + " " + email;
        wrongPasswords.take(limitKey);

        Optional<AppUser> user;
        try {
            user = findByEmailAndPassword(email, request.password());
        } catch (RuntimeException ourMistake) {
            // For example, the database did not answer. That is not a wrong password.
            wrongPasswords.giveBack(limitKey);
            throw ourMistake;
        }
        if (user.isEmpty()) {
            throw new ApiException(ErrorCode.BAD_CREDENTIALS);
        }
        wrongPasswords.giveBack(limitKey);
        return tokenService.createFor(user.get().getId());
    }

    /** Empty for an unknown email and for a wrong password. */
    private Optional<AppUser> findByEmailAndPassword(String email, String password) {
        Optional<AppUser> user = appUserRepository.findByEmail(email);
        // BCrypt is slow. Without this work, an unknown email would get a faster answer, and that would tell it too.
        String hash = user.map(AppUser::getPasswordHash).orElse(hashForUnknownEmail);
        // BCrypt compares only the first 72 bytes, so it would accept extra letters after them.
        boolean passwordIsRight = passwordEncoder.matches(password, hash) && !isTooLong(password);
        return passwordIsRight ? user : Optional.empty();
    }

    public UserResponse get(UUID userId) {
        return appUserRepository.findById(userId)
                .map(UserResponse::from)
                // Only possible if the account is deleted while this request is running.
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED));
    }

    private static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }

    private static String lowerCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
