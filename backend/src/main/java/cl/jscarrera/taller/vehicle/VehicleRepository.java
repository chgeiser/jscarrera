package cl.jscarrera.taller.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    boolean existsByPlateIgnoreCaseAndActiveTrueAndIdNot(String plate, Long id);

    boolean existsByVinIgnoreCaseAndActiveTrueAndIdNot(String vin, Long id);

    @Query("""
        SELECT v FROM Vehicle v
        WHERE (:activeOnly = false OR v.active = true)
          AND (:customerId IS NULL OR v.customerId = :customerId)
          AND (:q IS NULL OR lower(v.plate) LIKE :q OR lower(v.brand) LIKE :q OR lower(v.model) LIKE :q
               OR lower(v.vin) LIKE :q)
        """)
    Page<Vehicle> search(@Param("q") String q, @Param("customerId") Long customerId,
                         @Param("activeOnly") boolean activeOnly, Pageable pageable);
}
