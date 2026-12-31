package lk.apiguard.clinic.report;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Every search for a patient also asks for the owner. */
public interface ReportRepository extends JpaRepository<Report, Long> {

    Optional<Report> findByIdAndOwnerId(Long id, Long ownerId);

    List<Report> findByOwnerIdOrderById(Long ownerId);
}
