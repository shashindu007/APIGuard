package lk.apiguard.clinic.appointment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Every search for a patient also asks for the owner. */
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByIdAndOwnerId(Long id, Long ownerId);

    List<Appointment> findByOwnerIdOrderById(Long ownerId);
}
