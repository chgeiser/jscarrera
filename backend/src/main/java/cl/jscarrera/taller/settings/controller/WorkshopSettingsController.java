package cl.jscarrera.taller.settings.controller;

import cl.jscarrera.taller.settings.dto.SettingsDTO;
import cl.jscarrera.taller.settings.service.WorkshopSettingsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/settings")
public class WorkshopSettingsController {
    @Autowired
    private WorkshopSettingsService settingsService;

    @GetMapping
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    public ResponseEntity<List<SettingsDTO>> getAllSettings() {
        log.info("Getting all settings");
        return ResponseEntity.ok(settingsService.getAllSettings());
    }

    @GetMapping("/{key}")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    public ResponseEntity<SettingsDTO> getSettingByKey(@PathVariable String key) {
        log.info("Getting setting: {}", key);
        return ResponseEntity.ok(settingsService.getSettingByKey(key));
    }

    @PutMapping("/{key}")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    public ResponseEntity<SettingsDTO> updateSetting(@PathVariable String key, @RequestBody SettingsDTO request) {
        log.info("Updating setting: {}", key);
        SettingsDTO setting = settingsService.updateSetting(key, request.getValue());
        return ResponseEntity.ok(setting);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    public ResponseEntity<SettingsDTO> createSetting(@RequestBody SettingsDTO request) {
        log.info("Creating setting: {}", request.getKey());
        SettingsDTO setting = settingsService.createSetting(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(setting);
    }

    @DeleteMapping("/{key}")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    public ResponseEntity<Void> deleteSetting(@PathVariable String key) {
        log.info("Deleting setting: {}", key);
        settingsService.deleteSetting(key);
        return ResponseEntity.noContent().build();
    }
}
