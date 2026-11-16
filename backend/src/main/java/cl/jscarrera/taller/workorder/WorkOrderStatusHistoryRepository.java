package cl.jscarrera.taller.workorder;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkOrderStatusHistoryRepository extends JpaRepository<WorkOrderStatusHistory, Long> {
    Optional<WorkOrderStatusHistory> findFirstByWorkOrderIdOrderByChangedAtDesc(Long workOrderId);
}
