package cl.jscarrera.taller.workorder;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderItemRepository extends JpaRepository<WorkOrderItem, Long> {
    List<WorkOrderItem> findByOrderIdOrderByIdAsc(Long orderId);
}