package lk.apiguard.clinic.report;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse createReport(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody ReportRequest request) {
        return reportService.create(CurrentUser.idOf(token), request);
    }

    @GetMapping
    public List<ReportResponse> listReports(@AuthenticationPrincipal Jwt token) {
        return reportService.list(CurrentUser.idOf(token));
    }

    @GetMapping("/{id}")
    public ReportResponse getReport(@AuthenticationPrincipal Jwt token, @PathVariable Long id) {
        return reportService.get(CurrentUser.idOf(token), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReport(@AuthenticationPrincipal Jwt token, @PathVariable Long id) {
        reportService.delete(CurrentUser.idOf(token), id);
    }
}
