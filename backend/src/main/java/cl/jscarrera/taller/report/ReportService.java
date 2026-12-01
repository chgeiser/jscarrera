package cl.jscarrera.taller.report;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.mechanic.MechanicService;
import cl.jscarrera.taller.report.ReportRepositories.*;
import cl.jscarrera.taller.workorder.WorkOrderService;
import lombok.RequiredArgsConstructor;

/** Diagnósticos e informes técnicos asociados a una orden de trabajo. */
@Service
@RequiredArgsConstructor
public class ReportService {
    private final DiagnosisRepository diagnoses;
    private final TechnicalReportRepository reports;
    private final WorkOrderService orders;
    private final MechanicService mechanics;

    private static JsonNode orEmptyArray(JsonNode n) {
        return n == null || n.isNull() ? JsonNodeFactory.instance.arrayNode() : n;
    }

    private Long mechanic(Long id) {
        return id == null ? null : mechanics.find(id).getId();
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.DiagnosisResponse> listDiagnoses(Long orderId) {
        orders.find(orderId);
        return diagnoses.findByOrderIdOrderByIdAsc(orderId).stream().map(ReportDtos.DiagnosisResponse::from).toList();
    }

    @Transactional
    public ReportDtos.DiagnosisResponse createDiagnosis(Long orderId, ReportDtos.DiagnosisRequest req) {
        orders.find(orderId);
        Diagnosis d = new Diagnosis();
        d.setOrderId(orderId);
        applyDiagnosis(d, req);
        return ReportDtos.DiagnosisResponse.from(diagnoses.save(d));
    }

    @Transactional
    public ReportDtos.DiagnosisResponse updateDiagnosis(Long orderId, Long id, ReportDtos.DiagnosisRequest req) {
        Diagnosis d = diagnoses.findById(id).filter(x -> x.getOrderId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Diagnóstico no encontrado"));
        applyDiagnosis(d, req);
        return ReportDtos.DiagnosisResponse.from(d);
    }

    @Transactional
    public void deleteDiagnosis(Long orderId, Long id) {
        diagnoses.delete(diagnoses.findById(id).filter(x -> x.getOrderId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Diagnóstico no encontrado")));
    }

    private void applyDiagnosis(Diagnosis d, ReportDtos.DiagnosisRequest r) {
        d.setMechanicId(mechanic(r.mechanicId()));
        d.setSymptoms(r.symptoms());
        d.setObdCodes(orEmptyArray(r.obdCodes()));
        d.setFindings(r.findings());
        d.setPublicVisible(r.publicVisible() == null || r.publicVisible());
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.TechnicalReportResponse> listReports(Long orderId) {
        orders.find(orderId);
        return reports.findByOrderIdOrderByIdAsc(orderId).stream().map(ReportDtos.TechnicalReportResponse::from).toList();
    }

    @Transactional
    public ReportDtos.TechnicalReportResponse createReport(Long orderId, ReportDtos.TechnicalReportRequest req) {
        orders.find(orderId);
        TechnicalReport t = new TechnicalReport();
        t.setOrderId(orderId);
        applyReport(t, req);
        return ReportDtos.TechnicalReportResponse.from(reports.save(t));
    }

    @Transactional
    public ReportDtos.TechnicalReportResponse updateReport(Long orderId, Long id,
                                                           ReportDtos.TechnicalReportRequest req) {
        TechnicalReport t = reports.findById(id).filter(x -> x.getOrderId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Informe no encontrado"));
        applyReport(t, req);
        return ReportDtos.TechnicalReportResponse.from(t);
    }

    @Transactional
    public void deleteReport(Long orderId, Long id) {
        reports.delete(reports.findById(id).filter(x -> x.getOrderId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Informe no encontrado")));
    }

    private void applyReport(TechnicalReport t, ReportDtos.TechnicalReportRequest r) {
        t.setMechanicId(mechanic(r.mechanicId()));
        t.setTemplateId(r.templateId());
        t.setReportType(r.reportType().trim());
        t.setMileage(r.mileage());
        t.setPerformedOn(r.performedOn() == null ? LocalDate.now() : r.performedOn());
        t.setMeasurements(orEmptyArray(r.measurements()));
        t.setComponentsChecked(orEmptyArray(r.componentsChecked()));
        t.setComponentsReplaced(orEmptyArray(r.componentsReplaced()));
        t.setRecommendations(r.recommendations());
        t.setMechanicNotes(r.mechanicNotes());
        t.setPublicVisible(r.publicVisible() == null || r.publicVisible());
    }
}
