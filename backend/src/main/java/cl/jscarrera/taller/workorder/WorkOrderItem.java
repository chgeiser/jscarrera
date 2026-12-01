package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "work_order_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "service_id")
    private Long serviceId;

    @Column(name = "mechanic_id")
    private Long mechanicId;

    @Column(nullable = false, length = 300)
    private String description;

    @Column(columnDefinition = "TEXT")
    private String diagnosis;

    @Column(name = "procedure_done", columnDefinition = "TEXT")
    private String procedureDone;

    @Column(name = "technical_notes", columnDefinition = "TEXT")
    private String technicalNotes;

    @Column(name = "minutes_used", nullable = false)
    @Builder.Default
    private int minutesUsed = 0;

    @Column(name = "labor_price", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal laborPrice = BigDecimal.ZERO;

    @Column(name = "labor_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal laborCost = BigDecimal.ZERO;

    @Column(name = "public_visible", nullable = false)
    @Builder.Default
    private boolean publicVisible = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}