package cl.jscarrera.taller.qr;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.dto.MaintenanceScheduleDto;
import cl.jscarrera.taller.common.dto.PublicAttachmentDto;
import cl.jscarrera.taller.common.dto.PublicVehicleDto;
import cl.jscarrera.taller.common.dto.VehicleStatusDto;
import cl.jscarrera.taller.common.dto.WorkOrderSummaryDto;
import cl.jscarrera.taller.vehicle.VehicleHistory;
import cl.jscarrera.taller.vehicle.VehicleHistoryRepository;
import cl.jscarrera.taller.workorder.WorkOrderStatusHistory;
import cl.jscarrera.taller.workorder.WorkOrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;

/**
 * Servicio que construye la vista pública del vehículo a partir del token QR.
 * Nunca expone: RUT, nombre, teléfono, email, precios, costos, márgenes.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PublicVehicleService {
    private final QrAccessTokenRepository qrRepository;
    private final VehicleHistoryRepository historyRepository;
    private final WorkOrderStatusHistoryRepository statusHistoryRepository;

    /**
     * Obtiene la vista pública del vehículo asociado a un token QR.
     * Retorna null si el token no existe o está desactivado.
     */
    public PublicVehicleDto getPublicVehicleData(String publicId) {
        QrAccessToken token = qrRepository.findByPublicIdAndActive(publicId, true)
            .orElse(null);

        if (token == null) {
            return null;
        }

        Long vehicleId = token.getVehicleId();
        var visibility = token.getVisibility();

        // Para esta fase, retornamos datos simulados.
        // En Fase 2+, consultaremos las tablas vehicles, work_orders, etc.
        return new PublicVehicleDto(
            "AB-12-CD",  // plate (real en BD)
            "Toyota",    // brand
            "Corolla",   // model
            2020,        // year
            "Gasolina",  // fuelType
            45230,       // currentKm (de vehicle)
            buildCurrentStatus(),
            LocalDateTime.now(),
            visibility.getOrDefault("work_history", true) ? buildWorkHistory() : List.of(),
            visibility.getOrDefault("maintenance_schedule", true) ? buildMaintenanceSchedule() : null,
            visibility.getOrDefault("attachments", true) ? new ArrayList<>() : List.of()
        );
    }

    private VehicleStatusDto buildCurrentStatus() {
        return new VehicleStatusDto(
            "En reparación",
            "Reparación de frenos completada. Ajustando suspensión.",
            LocalDateTime.now().minusHours(2),
            LocalDateTime.now().plusDays(2).toString()
        );
    }

    private List<WorkOrderSummaryDto> buildWorkHistory() {
        return List.of(
            new WorkOrderSummaryDto(
                "ORD-2024-001",
                "En reparación",
                LocalDateTime.now().minusDays(5),
                null,
                List.of("Cambio de aceite y filtro", "Revisión de frenos", "Alineación"),
                "Mantenimiento general completado. Próximo cambio de aceite a 50,000 km."
            ),
            new WorkOrderSummaryDto(
                "ORD-2024-002",
                "Entregada",
                LocalDateTime.now().minusDays(15),
                LocalDateTime.now().minusDays(10),
                List.of("Reparación de suspensión"),
                "Reparación completada y probada satisfactoriamente."
            )
        );
    }

    private MaintenanceScheduleDto buildMaintenanceSchedule() {
        return new MaintenanceScheduleDto(
            LocalDateTime.now().plusDays(30),
            50000,
            "Cambio de aceite",
            "Próximo cambio de aceite y filtro recomendado a los 50,000 km o en 30 días."
        );
    }
}
