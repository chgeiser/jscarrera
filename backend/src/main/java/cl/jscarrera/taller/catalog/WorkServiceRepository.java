package cl.jscarrera.taller.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
