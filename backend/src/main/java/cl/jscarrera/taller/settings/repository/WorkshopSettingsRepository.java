package cl.jscarrera.taller.settings.repository;

import cl.jscarrera.taller.settings.entity.WorkshopSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WorkshopSettingsRepository extends JpaRepository<WorkshopSettings, String> {
    Optional<WorkshopSettings> findByKey(String key);
}
