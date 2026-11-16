package cl.jscarrera.taller.common.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO para la respuesta del portal público QR.
 * Nunca expone: RUT, nombre, teléfono, email, precios, costos, márgenes.
 */
public record PublicVehicleDto(
    String plate,
    String brand,
    String model,
    Integer year,
    String fuelType,
    Integer currentKm,
    VehicleStatusDto currentStatus,
    LocalDateTime lastUpdated,
    List<WorkOrderSummaryDto> workHistory,
    MaintenanceScheduleDto nextMaintenance,
    List<PublicAttachmentDto> attachments
) {}
