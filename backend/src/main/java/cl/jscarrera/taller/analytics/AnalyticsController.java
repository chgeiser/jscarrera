package cl.jscarrera.taller.analytics;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import cl.jscarrera.taller.common.BusinessException;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AnalyticsController {
    private static final MediaType XLSX =
        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final DashboardService dashboard;
    private final ReportService reports;
    private final ReportExporter exporter;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('DASHBOARD_READ')")
    public DashboardService.Dashboard dashboard(
            Authentication auth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        if (from != null && from.isAfter(end)) {
            throw new BusinessException("El rango de fechas es inválido");
        }
        return dashboard.build(from == null ? end.withDayOfMonth(1) : from, end, has(auth, "FINANCE_READ"));
    }

    @GetMapping("/reports/{type}")
    @PreAuthorize("hasAuthority('REPORT_READ')")
    public ResponseEntity<?> report(
            Authentication auth,
            @PathVariable ReportType type,
            @RequestParam(defaultValue = "json") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (type.isFinancial() && !has(auth, "FINANCE_READ")) {
            throw new org.springframework.security.access.AccessDeniedException("Requiere FINANCE_READ");
        }
        LocalDate end = to == null ? LocalDate.now() : to;
        ReportTable table = reports.build(type, from == null ? end.withDayOfMonth(1) : from, end);
        String name = "reporte-" + type.name().toLowerCase();
        return switch (format.toLowerCase()) {
            case "json" -> ResponseEntity.ok(table);
            case "xlsx" -> file(exporter.toXlsx(table), XLSX, name + ".xlsx");
            case "pdf" -> file(exporter.toPdf(table), MediaType.APPLICATION_PDF, name + ".pdf");
            default -> throw new BusinessException("Formato no soportado: " + format);
        };
    }

    private static ResponseEntity<byte[]> file(byte[] body, MediaType type, String filename) {
        return ResponseEntity.ok()
            .contentType(type)
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
            .body(body);
    }

    private static boolean has(Authentication auth, String authority) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(authority));
    }
}
