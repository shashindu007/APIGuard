package lk.apiguard.clinic.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import lk.apiguard.clinic.user.Role;
import lk.apiguard.clinic.user.User;
import lk.apiguard.clinic.user.UserRepository;
import lk.apiguard.clinic.user.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    /** The limit of BCrypt. It counts bytes, and one Sinhala letter needs 3. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public UserResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The password is longer than 72 bytes.");
        }
        String email = lowerCase(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This email already has an account.");
        }
        String passwordHash = passwordEncoder.encode(request.password());
        User user = userRepository.save(new User(email, passwordHash, request.name(), Role.PATIENT));
        return UserResponse.from(user);
    }

    /** An unknown email and a wrong password give the same answer, so login does not tell who has an account. */
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(lowerCase(request.email()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password."));
        return new LoginResponse(tokenService.createFor(user));
    }

    private static String lowerCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
