package lk.apiguard.clinic;

import java.util.List;

import jakarta.annotation.PostConstruct;
import lk.apiguard.clinic.doctor.Doctor;
import lk.apiguard.clinic.doctor.DoctorRepository;
import org.springframework.stereotype.Component;

/** Made-up start data. The database is in memory, so this runs at every start. */
@Component
class SeedData {

    private final DoctorRepository doctorRepository;

    SeedData(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    /** Runs before Tomcat accepts requests, so nobody can see an empty list. */
    @PostConstruct
    void saveDoctors() {
        // Doctor 1 must always exist: APIGuard creates appointments with doctorId 1.
        doctorRepository.saveAll(List.of(
                new Doctor(1L, "Dr. Perera", "General Practice"),
                new Doctor(2L, "Dr. Fernando", "Cardiology"),
                new Doctor(3L, "Dr. Nazeer", "Dermatology")));
    }
}
