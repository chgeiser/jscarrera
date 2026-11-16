package cl.jscarrera.taller.vehicle;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleHistoryRepository extends JpaRepository<VehicleHistory, Long> {
    List<VehicleHistory> findByVehicleIdOrderByOccurredAtDesc(Long vehicleId);

    @Query("SELECT vh FROM VehicleHistory vh WHERE vh.vehicleId = ?1 ORDER BY vh.occurredAt DESC LIMIT 10")
    List<VehicleHistory> findLatestByVehicleId(Long vehicleId);
}
