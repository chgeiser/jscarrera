package cl.jscarrera.taller.settings.service;

import cl.jscarrera.taller.settings.dto.SettingsDTO;
import cl.jscarrera.taller.settings.entity.WorkshopSettings;
import cl.jscarrera.taller.settings.repository.WorkshopSettingsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WorkshopSettingsService {
    @Autowired
    private WorkshopSettingsRepository settingsRepository;

    @Transactional(readOnly = true)
    public List<SettingsDTO> getAllSettings() {
        return settingsRepository.findAll().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SettingsDTO getSettingByKey(String key) {
        return settingsRepository.findByKey(key)
            .map(this::toDTO)
            .orElseThrow(() -> new RuntimeException("Setting not found: " + key));
    }

    @Transactional
    public SettingsDTO updateSetting(String key, String value) {
        WorkshopSettings setting = settingsRepository.findByKey(key)
            .orElseGet(() -> WorkshopSettings.builder().key(key).build());

        setting.setValue(value);
        WorkshopSettings saved = settingsRepository.save(setting);
        log.info("Setting updated: {}", key);
        return toDTO(saved);
    }

    @Transactional
    public SettingsDTO createSetting(SettingsDTO dto) {
        if (settingsRepository.findByKey(dto.getKey()).isPresent()) {
            throw new RuntimeException("Setting key already exists: " + dto.getKey());
        }
        WorkshopSettings setting = WorkshopSettings.builder()
            .key(dto.getKey())
            .value(dto.getValue())
            .description(dto.getDescription())
            .build();
        WorkshopSettings saved = settingsRepository.save(setting);
        return toDTO(saved);
    }

    @Transactional
    public void deleteSetting(String key) {
        WorkshopSettings setting = settingsRepository.findByKey(key)
            .orElseThrow(() -> new RuntimeException("Setting not found: " + key));
        settingsRepository.delete(setting);
        log.info("Setting deleted: {}", key);
    }

    private SettingsDTO toDTO(WorkshopSettings setting) {
        return SettingsDTO.builder()
            .key(setting.getKey())
            .value(setting.getValue())
            .description(setting.getDescription())
            .build();
    }
}
