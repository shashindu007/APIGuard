package lk.apiguard.server.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** No rules for the password here: a password that is too short is simply wrong. */
public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank String password) {
}
