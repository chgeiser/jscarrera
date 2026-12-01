package cl.jscarrera.taller.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkCategoryRepository extends JpaRepository<WorkCategory, Long> {
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByNameIgnoreCase(String name);

    List<WorkCategory> findAllByOrderByNameAsc();
}
