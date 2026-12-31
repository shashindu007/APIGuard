package lk.apiguard.clinic.auth;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(@Schema(requiredMode = REQUIRED) String token) {
}
