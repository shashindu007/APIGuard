package lk.apiguard.clinic.appointment;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/** The JSON that we send. An empty note is left out, because the OpenAPI file promises text and not null. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AppointmentResponse(
        @Schema(requiredMode = REQUIRED) Long id,
        @Schema(requiredMode = REQUIRED) Long ownerId,
        @Schema(requiredMode = REQUIRED) Long doctorId,
        @Schema(requiredMode = REQUIRED) LocalDate date,
        String note) {

    static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(appointment.getId(), appointment.getOwnerId(), appointment.getDoctorId(),
                appointment.getDate(), appointment.getNote());
    }
}
