package lk.apiguard.clinic;

import java.util.List;

import jakarta.annotation.PostConstruct;
import lk.apiguard.clinic.doctor.Doctor;
import lk.apiguard.clinic.doctor.DoctorRepository;
import lk.apiguard.clinic.user.Role;
import lk.apiguard.clinic.user.User;
import lk.apiguard.clinic.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Made-up start data. The database is in memory, so this runs at every start. */
@Component
class SeedData {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    SeedData(DoctorRepository doctorRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Runs before Tomcat accepts requests, so nobody can see an empty list. */
    @PostConstruct
    void save() {
        // Doctor 1 must always exist: APIGuard creates appointments with doctorId 1.
        doctorRepository.saveAll(List.of(
                new Doctor(1L, "Dr. Perera", "General Practice"),
                new Doctor(2L, "Dr. Fernando", "Cardiology"),
                new Doctor(3L, "Dr. Nazeer", "Dermatology")));

        // The database counts from 1, so this order gives the same IDs at every start: 1, 2 and 3.
        // These passwords are public. They are in the README of this practice API.
        saveUser("admin@example.com", "Clinic-Admin-2027", "Clinic Admin", Role.ADMIN);
        saveUser("patient.a@example.com", "Patient-A-2027", "Patient A", Role.PATIENT);
        saveUser("patient.b@example.com", "Patient-B-2027", "Patient B", Role.PATIENT);
    }

    private void saveUser(String email, String password, String name, Role role) {
        userRepository.save(new User(email, passwordEncoder.encode(password), name, role));
    }
}
