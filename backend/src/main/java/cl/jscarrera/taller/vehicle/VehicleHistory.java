package cl.jscarrera.taller.vehicle;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

/**
 * Historial público del vehículo: cambios de estado de órdenes y eventos relevantes
 * que se muestran en el portal QR sin PII ni información de costos.
 */
@Entity
@Table(name = "vehicle_history", indexes = {
    @Index(name = "idx_vh_vehicle_id", columnList = "vehicle_id"),
    @Index(name = "idx_vh_occurred_at", columnList = "occurred_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long vehicleId;

    @Column(nullable = false)
    private Long workOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HistoryEventType type;

    @Column(columnDefinition = "text")
    private String publicSummary;

    @Column(nullable = false)
    private LocalDateTime occurredAt;

    @Column(nullable = false)
    private Integer km;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public enum HistoryEventType {
        ORDER_RECEIVED,
        DIAGNOSIS_STARTED,
        AUTHORIZATION_PENDING,
        REPAIR_STARTED,
        TESTING,
        COMPLETED,
        DELIVERED,
        CANCELLED
    }
}
