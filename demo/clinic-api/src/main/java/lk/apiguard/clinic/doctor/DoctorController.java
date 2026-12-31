package lk.apiguard.clinic.doctor;

import java.util.List;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    /**
     * Public on purpose: a patient can see the doctors before login.
     * The method name becomes the operationId in the OpenAPI file, so it must be unique in the API.
     */
    @SecurityRequirements // Empty: no login needed.
    @GetMapping("/doctors")
    public List<DoctorResponse> listDoctors() {
        return doctorService.findAll();
    }
}
