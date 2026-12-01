package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkOrderChargeRepository extends JpaRepository<WorkOrderCharge, Long> {
    List<WorkOrderCharge> findByOrderIdOrderByIdAsc(Long orderId);

    @Query("SELECT COALESCE(SUM(c.amount), 0) FROM WorkOrderCharge c WHERE c.orderId = :orderId AND c.kind = :kind")
    BigDecimal sum(@Param("orderId") Long orderId, @Param("kind") WorkOrderCharge.Kind kind);
}
