package cl.jscarrera.taller.workorder;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderMechanicRepository extends JpaRepository<WorkOrderMechanic, WorkOrderMechanic.Key> {
    List<WorkOrderMechanic> findByOrderId(Long orderId);
}
