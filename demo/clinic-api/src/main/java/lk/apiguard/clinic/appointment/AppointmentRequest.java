package lk.apiguard.clinic.appointment;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * For create and update. There is no ownerId here on purpose: the owner comes from the token.
 * The example must be a real doctor, because APIGuard uses it to create appointments.
 */
public record AppointmentRequest(
        @NotNull @Schema(example = "1") Long doctorId,
        @NotNull LocalDate date,
        @Size(max = 200) String note) {
}
