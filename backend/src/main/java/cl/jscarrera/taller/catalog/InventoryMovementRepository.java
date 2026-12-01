package cl.jscarrera.taller.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findTop50ByPartIdOrderByCreatedAtDescIdDesc(Long partId);
}
