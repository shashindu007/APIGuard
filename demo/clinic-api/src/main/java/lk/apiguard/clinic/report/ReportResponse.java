package lk.apiguard.clinic.report;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;

/** The JSON that we send. The Report entity itself never leaves the service. */
public record ReportResponse(
        @Schema(requiredMode = REQUIRED) Long id,
        @Schema(requiredMode = REQUIRED) Long ownerId,
        @Schema(requiredMode = REQUIRED) String title,
        @Schema(requiredMode = REQUIRED) String content) {

    static ReportResponse from(Report report) {
        return new ReportResponse(report.getId(), report.getOwnerId(), report.getTitle(), report.getContent());
    }
}
