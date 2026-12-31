package lk.apiguard.clinic.familymember;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** For create and update. There is no ownerId here on purpose: the owner comes from the token. */
public record FamilyMemberRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull Relationship relationship,
        @Min(1900) @Max(2026) Integer birthYear,
        @Size(max = 200) String note) {
}
