package cl.jscarrera.taller.workorder;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "vehicle_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_id", nullable = false)
    private Long vehicleId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "event_type", nullable = false, length = 30)
    private String eventType;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "public_summary", columnDefinition = "TEXT")
    private String publicSummary;

    private Integer mileage;

    @Column(name = "public_visible", nullable = false)
    @Builder.Default
    private boolean publicVisible = true;

    @Column(name = "occurred_at", nullable = false)
    @Builder.Default
    private Instant occurredAt = Instant.now();
}