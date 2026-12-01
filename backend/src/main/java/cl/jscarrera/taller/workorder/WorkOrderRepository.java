package cl.jscarrera.taller.workorder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {
    @Query("""
        SELECT o FROM WorkOrder o
        WHERE (:status IS NULL OR o.status = :status)
          AND (:customerId IS NULL OR o.customerId = :customerId)
          AND (:vehicleId IS NULL OR o.vehicleId = :vehicleId)
        """)
    Page<WorkOrder> search(@Param("status") WorkOrderStatus status, @Param("customerId") Long customerId,
                           @Param("vehicleId") Long vehicleId, Pageable pageable);

    boolean existsByVehicleIdAndStatusNotIn(Long vehicleId, java.util.Collection<WorkOrderStatus> statuses);
}