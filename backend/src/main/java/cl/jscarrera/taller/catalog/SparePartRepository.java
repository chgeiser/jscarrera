package cl.jscarrera.taller.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
