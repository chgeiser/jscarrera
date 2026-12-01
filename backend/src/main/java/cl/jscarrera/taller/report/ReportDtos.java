package cl.jscarrera.taller.report;

import java.time.LocalDate;

import com.fasterxml.jackson.databind.JsonNode;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ReportDtos {
    private ReportDtos() {}

    public record DiagnosisRequest(Long mechanicId, String symptoms, JsonNode obdCodes, String findings,
                                   Boolean publicVisible) {}

    public record DiagnosisResponse(Long id, Long orderId, Long mechanicId, String symptoms, JsonNode obdCodes,
                                    String findings, boolean publicVisible) {
        static DiagnosisResponse from(Diagnosis d) {
            return new DiagnosisResponse(d.getId(), d.getOrderId(), d.getMechanicId(), d.getSymptoms(),
                d.getObdCodes(), d.getFindings(), d.isPublicVisible());
        }
    }

    public record TechnicalReportRequest(
        Long mechanicId,
        Long templateId,
        @NotBlank @Size(max = 60) String reportType,
        @Min(0) Integer mileage,
        LocalDate performedOn,
        JsonNode measurements,
        JsonNode componentsChecked,
        JsonNode componentsReplaced,
        String recommendations,
        String mechanicNotes,
        Boolean publicVisible
    ) {}

    public record TechnicalReportResponse(Long id, Long orderId, Long mechanicId, Long templateId, String reportType,
                                          Integer mileage, LocalDate performedOn, JsonNode measurements,
                                          JsonNode componentsChecked, JsonNode componentsReplaced,
                                          String recommendations, String mechanicNotes, boolean publicVisible) {
        static TechnicalReportResponse from(TechnicalReport r) {
            return new TechnicalReportResponse(r.getId(), r.getOrderId(), r.getMechanicId(), r.getTemplateId(),
                r.getReportType(), r.getMileage(), r.getPerformedOn(), r.getMeasurements(),
                r.getComponentsChecked(), r.getComponentsReplaced(), r.getRecommendations(), r.getMechanicNotes(),
                r.isPublicVisible());
        }
    }
}
