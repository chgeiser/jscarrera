package cl.jscarrera.taller.workorder;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleHistoryRepository extends JpaRepository<VehicleHistory, Long> {
    List<VehicleHistory> findByVehicleIdOrderByOccurredAtDesc(Long vehicleId);
}