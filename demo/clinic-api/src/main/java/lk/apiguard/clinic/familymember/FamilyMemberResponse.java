package lk.apiguard.clinic.familymember;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/** The JSON that we send. Empty optional fields are left out, because the OpenAPI file does not promise null. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FamilyMemberResponse(
        @Schema(requiredMode = REQUIRED) Long id,
        @Schema(requiredMode = REQUIRED) Long ownerId,
        @Schema(requiredMode = REQUIRED) String name,
        @Schema(requiredMode = REQUIRED) Relationship relationship,
        Integer birthYear,
        String note) {

    static FamilyMemberResponse from(FamilyMember member) {
        return new FamilyMemberResponse(member.getId(), member.getOwnerId(), member.getName(),
                member.getRelationship(), member.getBirthYear(), member.getNote());
    }
}
