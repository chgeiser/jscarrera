package cl.jscarrera.taller.report;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public final class ReportRepositories {
    private ReportRepositories() {}

    public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {
        List<Diagnosis> findByOrderIdOrderByIdAsc(Long orderId);
    }

    public interface TechnicalReportRepository extends JpaRepository<TechnicalReport, Long> {
        List<TechnicalReport> findByOrderIdOrderByIdAsc(Long orderId);
    }
}
