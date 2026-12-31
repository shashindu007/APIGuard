package lk.apiguard.clinic.familymember;

import java.util.List;

import lk.apiguard.clinic.bug.Bug;
import lk.apiguard.clinic.bug.BugSwitches;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The first parameter is always the logged-in user. */
@Service
public class FamilyMemberService {

    private final FamilyMemberRepository familyMemberRepository;
    private final BugSwitches bugs;

    public FamilyMemberService(FamilyMemberRepository familyMemberRepository, BugSwitches bugs) {
        this.familyMemberRepository = familyMemberRepository;
        this.bugs = bugs;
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
        FamilyMember member = bugs.isOn(Bug.B07) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        return FamilyMemberResponse.from(member);
    }

    public FamilyMemberResponse update(Long ownerId, Long id, FamilyMemberRequest request) {
        FamilyMember member = bugs.isOn(Bug.B08) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        member.update(request.name(), request.relationship(), request.birthYear(), request.note());
        FamilyMember saved = familyMemberRepository.save(member);
        // Only B08 comes here with another patient's record. This check is too late: the change is already saved.
        // Do not add @Transactional to this method, because the exception would then undo the change.
        if (!saved.getOwnerId().equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return FamilyMemberResponse.from(saved);
    }

    public void delete(Long ownerId, Long id) {
        familyMemberRepository.delete(findOwn(ownerId, id));
    }

    /** The owner check. Another patient's record gives the same 404 as a record that does not exist. */
    private FamilyMember findOwn(Long ownerId, Long id) {
        return familyMemberRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** A bug on purpose: anybody gets the record. */
    private FamilyMember findWithoutOwnerCheck(Long id) {
        return familyMemberRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
