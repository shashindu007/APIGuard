package lk.apiguard.clinic.familymember;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The first parameter is always the logged-in user. */
@Service
public class FamilyMemberService {

    private final FamilyMemberRepository familyMemberRepository;

    public FamilyMemberService(FamilyMemberRepository familyMemberRepository) {
        this.familyMemberRepository = familyMemberRepository;
    }

    public FamilyMemberResponse create(Long ownerId, FamilyMemberRequest request) {
        FamilyMember member = new FamilyMember(ownerId, request.name(), request.relationship(), request.birthYear(),
                request.note());
        return FamilyMemberResponse.from(familyMemberRepository.save(member));
    }

    public List<FamilyMemberResponse> list(Long ownerId) {
        return familyMemberRepository.findByOwnerIdOrderById(ownerId).stream()
                .map(FamilyMemberResponse::from)
                .toList();
    }

    public FamilyMemberResponse get(Long ownerId, Long id) {
        return FamilyMemberResponse.from(findOwn(ownerId, id));
    }

    public FamilyMemberResponse update(Long ownerId, Long id, FamilyMemberRequest request) {
        FamilyMember member = findOwn(ownerId, id);
        member.update(request.name(), request.relationship(), request.birthYear(), request.note());
        return FamilyMemberResponse.from(familyMemberRepository.save(member));
    }

    public void delete(Long ownerId, Long id) {
        familyMemberRepository.delete(findOwn(ownerId, id));
    }

    /** The owner check. Another patient's record gives the same 404 as a record that does not exist. */
    private FamilyMember findOwn(Long ownerId, Long id) {
        return familyMemberRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
