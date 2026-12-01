package cl.jscarrera.taller.report;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/work-orders/{orderId}")
@RequiredArgsConstructor
public class ReportController {
    private static final String READ = "hasAnyAuthority('ORDER_READ_ALL','REPORT_TECH_WRITE')";
    private static final String WRITE = "hasAuthority('REPORT_TECH_WRITE')";
    private final ReportService service;

    @GetMapping("/diagnoses")
    @PreAuthorize(READ)
    public List<ReportDtos.DiagnosisResponse> diagnoses(@PathVariable Long orderId) {
        return service.listDiagnoses(orderId);
    }

    @PostMapping("/diagnoses")
    @PreAuthorize(WRITE)
    public ReportDtos.DiagnosisResponse createDiagnosis(@PathVariable Long orderId,
                                                        @Valid @RequestBody ReportDtos.DiagnosisRequest req) {
        return service.createDiagnosis(orderId, req);
    }

    @PutMapping("/diagnoses/{id}")
    @PreAuthorize(WRITE)
    public ReportDtos.DiagnosisResponse updateDiagnosis(@PathVariable Long orderId, @PathVariable Long id,
                                                        @Valid @RequestBody ReportDtos.DiagnosisRequest req) {
        return service.updateDiagnosis(orderId, id, req);
    }

    @DeleteMapping("/diagnoses/{id}")
    @PreAuthorize(WRITE)
    public void deleteDiagnosis(@PathVariable Long orderId, @PathVariable Long id) {
        service.deleteDiagnosis(orderId, id);
    }

    @GetMapping("/technical-reports")
    @PreAuthorize(READ)
    public List<ReportDtos.TechnicalReportResponse> reports(@PathVariable Long orderId) {
        return service.listReports(orderId);
    }

    @PostMapping("/technical-reports")
    @PreAuthorize(WRITE)
    public ReportDtos.TechnicalReportResponse createReport(@PathVariable Long orderId,
                                                           @Valid @RequestBody ReportDtos.TechnicalReportRequest req) {
        return service.createReport(orderId, req);
    }

    @PutMapping("/technical-reports/{id}")
    @PreAuthorize(WRITE)
    public ReportDtos.TechnicalReportResponse updateReport(@PathVariable Long orderId, @PathVariable Long id,
                                                           @Valid @RequestBody ReportDtos.TechnicalReportRequest req) {
        return service.updateReport(orderId, id, req);
    }

    @DeleteMapping("/technical-reports/{id}")
    @PreAuthorize(WRITE)
    public void deleteReport(@PathVariable Long orderId, @PathVariable Long id) {
        service.deleteReport(orderId, id);
    }
}
