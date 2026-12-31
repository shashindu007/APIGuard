package lk.apiguard.clinic.auth;

import org.springframework.security.oauth2.jwt.Jwt;

/** Who is asking? The ID comes from the checked token, never from the request, so nobody can choose another one. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long idOf(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
