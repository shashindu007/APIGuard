package lk.apiguard.clinic.familymember;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/family-members")
public class FamilyMemberController {

    private final FamilyMemberService familyMemberService;

    public FamilyMemberController(FamilyMemberService familyMemberService) {
        this.familyMemberService = familyMemberService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FamilyMemberResponse createFamilyMember(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody FamilyMemberRequest request) {
        return familyMemberService.create(CurrentUser.idOf(token), request);
    }

    @GetMapping
    public List<FamilyMemberResponse> listFamilyMembers(@AuthenticationPrincipal Jwt token) {
        return familyMemberService.list(CurrentUser.idOf(token));
    }

    @GetMapping("/{id}")
    public FamilyMemberResponse getFamilyMember(@AuthenticationPrincipal Jwt token, @PathVariable Long id) {
        // Only B07 lets a request without a token come here. Then there is no user, and "nobody" owns no records.
        Long userId = token == null ? null : CurrentUser.idOf(token);
        return familyMemberService.get(userId, id);
    }

    @PutMapping("/{id}")
    public FamilyMemberResponse updateFamilyMember(@AuthenticationPrincipal Jwt token, @PathVariable Long id,
            @Valid @RequestBody FamilyMemberRequest request) {
        return familyMemberService.update(CurrentUser.idOf(token), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFamilyMember(@AuthenticationPrincipal Jwt token, @PathVariable Long id) {
        familyMemberService.delete(CurrentUser.idOf(token), id);
    }
}
