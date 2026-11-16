package cl.jscarrera.taller.qr;

import java.time.LocalDateTime;
import java.util.Map;

import jakarta.persistence.*;
import lombok.*;

/**
 * Token de acceso público para vehículos: genera un ID aleatorio opaco (sin relación con BD).
 * Permite compartir historial de reparación sin exponer IDs ni datos personales.
 */
@Entity
@Table(name = "qr_access_tokens", indexes = {
    @Index(name = "idx_qr_public_id", columnList = "public_id", unique = true),
    @Index(name = "idx_qr_vehicle_id", columnList = "vehicle_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QrAccessToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String publicId;

    @Column(nullable = false)
    private Long vehicleId;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Boolean> visibility = Map.of(
        "vehicle_details", true,
        "work_history", true,
        "maintenance_schedule", true,
        "attachments", true,
        "status_timeline", true
    );

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime regeneratedAt = LocalDateTime.now();

    @Column(nullable = false)
    private String createdBy = "system";

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (regeneratedAt == null) {
            regeneratedAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        regeneratedAt = LocalDateTime.now();
    }
}
