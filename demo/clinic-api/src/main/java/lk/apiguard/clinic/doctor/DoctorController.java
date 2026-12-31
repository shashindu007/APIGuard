package lk.apiguard.clinic.doctor;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    /** Public on purpose: a patient can see the doctors before login. */
    @GetMapping("/doctors")
    public List<DoctorResponse> findAll() {
        return doctorService.findAll();
    }
}
