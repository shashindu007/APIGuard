package lk.apiguard.clinic.report;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The first parameter is always the logged-in user. */
@Service
public class ReportService {

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public ReportResponse create(Long ownerId, ReportRequest request) {
        Report report = new Report(ownerId, request.title(), request.content());
        return ReportResponse.from(reportRepository.save(report));
    }

    public List<ReportResponse> list(Long ownerId) {
        return reportRepository.findByOwnerIdOrderById(ownerId).stream()
                .map(ReportResponse::from)
                .toList();
    }

    public ReportResponse get(Long ownerId, Long id) {
        return ReportResponse.from(findOwn(ownerId, id));
    }

    public void delete(Long ownerId, Long id) {
        reportRepository.delete(findOwn(ownerId, id));
    }

    /** The owner check. Another patient's record gives the same 404 as a record that does not exist. */
    private Report findOwn(Long ownerId, Long id) {
        return reportRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
