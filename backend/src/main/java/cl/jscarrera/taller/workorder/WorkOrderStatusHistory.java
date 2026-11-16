package cl.jscarrera.taller.workorder;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

/**
 * Registro de cambios de estado: auditoría de transiciones en órdenes de trabajo.
 */
@Entity
@Table(name = "work_order_status_history", indexes = {
    @Index(name = "idx_wosh_order_id", columnList = "work_order_id"),
    @Index(name = "idx_wosh_changed_at", columnList = "changed_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrderStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long workOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOrderStatus toStatus;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    @Column(nullable = false)
    private String changedBy = "system";

    @PrePersist
    protected void onCreate() {
        if (changedAt == null) {
            changedAt = LocalDateTime.now();
        }
    }
}
