package lk.apiguard.clinic.appointment;

import java.util.List;

import jakarta.validation.Valid;
import lk.apiguard.clinic.auth.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse createAppointment(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.create(CurrentUser.idOf(token), request);
    }

    @GetMapping
    public List<AppointmentResponse> listAppointments(@AuthenticationPrincipal Jwt token) {
        return appointmentService.list(CurrentUser.idOf(token));
    }

    @GetMapping("/search")
    public List<AppointmentResponse> searchAppointments(@AuthenticationPrincipal Jwt token,
            @RequestParam Long patientId) {
        return appointmentService.search(CurrentUser.idOf(token), patientId);
    }

    @GetMapping("/{id}")
    public AppointmentResponse getAppointment(@AuthenticationPrincipal Jwt token, @PathVariable Long id) {
        return appointmentService.get(CurrentUser.idOf(token), id);
    }

    @PutMapping("/{id}")
    public AppointmentResponse updateAppointment(@AuthenticationPrincipal Jwt token, @PathVariable Long id,
            @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.update(CurrentUser.idOf(token), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAppointment(@AuthenticationPrincipal Jwt token, @PathVariable Long id) {
        appointmentService.delete(CurrentUser.idOf(token), id);
    }
}
