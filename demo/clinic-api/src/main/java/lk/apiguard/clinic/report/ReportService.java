package lk.apiguard.clinic.report;

import java.util.List;

import lk.apiguard.clinic.bug.Bug;
import lk.apiguard.clinic.bug.BugSwitches;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The first parameter is always the logged-in user. */
@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final BugSwitches bugs;

    public ReportService(ReportRepository reportRepository, BugSwitches bugs) {
        this.reportRepository = reportRepository;
        this.bugs = bugs;
    }

    public ReportResponse create(Long ownerId, ReportRequest request) {
        Report report = new Report(ownerId, request.title(), request.content());
        return ReportResponse.from(reportRepository.save(report));
    }

    public List<ReportResponse> list(Long ownerId) {
        List<Report> reports = bugs.isOn(Bug.B06)
                ? reportRepository.findAll(Sort.by("id"))
                : reportRepository.findByOwnerIdOrderById(ownerId);
        return reports.stream()
                .map(ReportResponse::from)
                .toList();
    }

    public ReportResponse get(Long ownerId, Long id) {
        Report report = bugs.isOn(Bug.B04) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        return ReportResponse.from(report);
    }

    public void delete(Long ownerId, Long id) {
        Report report = bugs.isOn(Bug.B05) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        reportRepository.delete(report);
    }

    /** The owner check. Another patient's record gives the same 404 as a record that does not exist. */
    private Report findOwn(Long ownerId, Long id) {
        return reportRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** A bug on purpose: any logged-in patient gets the record. */
    private Report findWithoutOwnerCheck(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
