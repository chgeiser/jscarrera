package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "work_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Lo asigna la base (work_order_number_seq).
    @Column(nullable = false, insertable = false, updatable = false)
    private Long number;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "vehicle_id", nullable = false)
    private Long vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private WorkOrderStatus status = WorkOrderStatus.RECEIVED;

    @Column(name = "entry_at", nullable = false)
    @Builder.Default
    private Instant entryAt = Instant.now();

    @Column(name = "entry_mileage")
    private Integer entryMileage;

    @Column(name = "fuel_level", length = 20)
    private String fuelLevel;

    @Column(name = "customer_complaint", columnDefinition = "TEXT")
    private String customerComplaint;

    @Column(name = "initial_diagnosis", columnDefinition = "TEXT")
    private String initialDiagnosis;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "estimated_delivery")
    private Instant estimatedDelivery;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal discount = BigDecimal.ZERO;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal taxRate = new BigDecimal("19.00");

    @Column(name = "total_billed", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalBilled = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "created_by")
    private Long createdBy;

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}