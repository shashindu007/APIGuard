package lk.apiguard.clinic.familymember;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Every search for a patient also asks for the owner. */
public interface FamilyMemberRepository extends JpaRepository<FamilyMember, Long> {

    Optional<FamilyMember> findByIdAndOwnerId(Long id, Long ownerId);

    List<FamilyMember> findByOwnerIdOrderById(Long ownerId);
}
