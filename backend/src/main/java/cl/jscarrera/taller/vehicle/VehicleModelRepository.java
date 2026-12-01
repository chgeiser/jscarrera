package cl.jscarrera.taller.vehicle;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleModelRepository extends JpaRepository<VehicleModel, Long> {
    List<VehicleModel> findByBrandIdAndActiveTrueOrderByNameAsc(Long brandId);

    List<VehicleModel> findByBrandIdOrderByNameAsc(Long brandId);

    boolean existsByBrandIdAndNameIgnoreCaseAndIdNot(Long brandId, String name, Long id);
}
