package lk.apiguard.server.auth;

import java.util.UUID;

/** What we show about a user. The password hash is not here, so it can never be sent by accident. */
public record UserResponse(UUID id, String email) {

    static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail());
    }
}
