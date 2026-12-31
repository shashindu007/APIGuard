package lk.apiguard.clinic.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** There is no ownerId here on purpose: the owner comes from the token. */
public record ReportRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 2000) String content) {
}
