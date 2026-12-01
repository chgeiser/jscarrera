package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class WorkOrderDtos {
    private WorkOrderDtos() {}

    public record CreateRequest(
        @NotNull Long customerId,
        @NotNull Long vehicleId,
        @Min(0) Integer entryMileage,
        @Size(max = 20) String fuelLevel,
        String customerComplaint,
        String initialDiagnosis,
        String notes,
        Instant estimatedDelivery
    ) {}

    public record UpdateRequest(
        @Size(max = 20) String fuelLevel,
        String customerComplaint,
        String initialDiagnosis,
        String notes,
        Instant estimatedDelivery,
        @DecimalMin("0") BigDecimal discount,
        @DecimalMin("0") BigDecimal taxRate
    ) {}

    public record StatusRequest(@NotNull WorkOrderStatus status, @Size(max = 300) String comment) {}

    public record ItemRequest(
        @NotBlank @Size(max = 300) String description,
        String diagnosis,
        String procedureDone,
        String technicalNotes,
        @Min(0) Integer minutesUsed,
        @DecimalMin("0") BigDecimal laborPrice,
        @DecimalMin("0") BigDecimal laborCost,
        Boolean publicVisible
    ) {}

    public record ItemResponse(Long id, String description, String diagnosis, String procedureDone,
                               String technicalNotes, int minutesUsed, BigDecimal laborPrice,
                               BigDecimal laborCost, boolean publicVisible) {
        static ItemResponse from(WorkOrderItem i) {
            return new ItemResponse(i.getId(), i.getDescription(), i.getDiagnosis(), i.getProcedureDone(),
                i.getTechnicalNotes(), i.getMinutesUsed(), i.getLaborPrice(), i.getLaborCost(), i.isPublicVisible());
        }
    }

    public record HistoryResponse(WorkOrderStatus from, WorkOrderStatus to, Long changedBy, Instant changedAt,
                                  String comment) {
        static HistoryResponse from(WorkOrderStatusHistory h) {
            return new HistoryResponse(h.getFromStatus(), h.getToStatus(), h.getChangedBy(), h.getChangedAt(),
                h.getComment());
        }
    }

    public record Summary(Long id, Long number, Long customerId, Long vehicleId, WorkOrderStatus status,
                          String statusLabel, Instant entryAt, Instant estimatedDelivery, Instant deliveredAt,
                          BigDecimal totalBilled) {
        static Summary from(WorkOrder o) {
            return new Summary(o.getId(), o.getNumber(), o.getCustomerId(), o.getVehicleId(), o.getStatus(),
                o.getStatus().getDisplayName(), o.getEntryAt(), o.getEstimatedDelivery(), o.getDeliveredAt(),
                o.getTotalBilled());
        }
    }

    public record Detail(Summary order, Integer entryMileage, String fuelLevel, String customerComplaint,
                         String initialDiagnosis, String notes, BigDecimal discount, BigDecimal taxRate,
                         List<ItemResponse> items, List<HistoryResponse> history, List<WorkOrderStatus> nextStatuses) {}
}