package cl.jscarrera.taller.workorder;

import java.io.Serializable;
import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "work_order_mechanics")
@IdClass(WorkOrderMechanic.Key.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrderMechanic {
    @Id
    @Column(name = "order_id")
    private Long orderId;

    @Id
    @Column(name = "mechanic_id")
    private Long mechanicId;

    @Column(name = "hours_worked", nullable = false, precision = 8, scale = 2)
    @Builder.Default
    private BigDecimal hoursWorked = BigDecimal.ZERO;

    @Column(length = 300)
    private String activity;

    @Column(name = "commission_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal commissionAmount = BigDecimal.ZERO;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {
        private Long orderId;
        private Long mechanicId;
    }
}
