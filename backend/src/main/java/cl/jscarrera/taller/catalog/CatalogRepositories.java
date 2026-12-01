package cl.jscarrera.taller.catalog;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public final class CatalogRepositories {
    private CatalogRepositories() {}

    public interface WorkCategoryRepository extends JpaRepository<WorkCategory, Long> {
        boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

        boolean existsByNameIgnoreCase(String name);

        List<WorkCategory> findAllByOrderByNameAsc();
    }

    public interface WorkServiceRepository extends JpaRepository<WorkService, Long> {
        boolean existsByCodeIgnoreCase(String code);

        boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

        @Query("""
            SELECT s FROM WorkService s
            WHERE (:activeOnly = false OR s.active = true)
              AND (:categoryId IS NULL OR s.categoryId = :categoryId)
              AND (:q IS NULL OR lower(s.code) LIKE :q OR lower(s.name) LIKE :q)
            """)
        Page<WorkService> search(@Param("q") String q, @Param("categoryId") Long categoryId,
                                 @Param("activeOnly") boolean activeOnly, Pageable pageable);
    }

    public interface SparePartRepository extends JpaRepository<SparePart, Long> {
        boolean existsBySkuIgnoreCase(String sku);

        boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

        @Query("""
            SELECT p FROM SparePart p
            WHERE (:activeOnly = false OR p.active = true)
              AND (:lowStock = false OR p.stock <= p.minStock)
              AND (:q IS NULL OR lower(p.sku) LIKE :q OR lower(p.name) LIKE :q OR lower(p.brand) LIKE :q)
            """)
        Page<SparePart> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly,
                               @Param("lowStock") boolean lowStock, Pageable pageable);
    }

    public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
        List<InventoryMovement> findTop50ByPartIdOrderByCreatedAtDescIdDesc(Long partId);
    }
}
