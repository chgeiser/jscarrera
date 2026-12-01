package cl.jscarrera.taller.workorder;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderStatusHistoryRepository extends JpaRepository<WorkOrderStatusHistory, Long> {
    List<WorkOrderStatusHistory> findByOrderIdOrderByChangedAtAscIdAsc(Long orderId);
}