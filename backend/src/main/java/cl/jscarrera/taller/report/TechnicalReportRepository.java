package cl.jscarrera.taller.report;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TechnicalReportRepository extends JpaRepository<TechnicalReport, Long> {
    List<TechnicalReport> findByOrderIdOrderByIdAsc(Long orderId);
}
