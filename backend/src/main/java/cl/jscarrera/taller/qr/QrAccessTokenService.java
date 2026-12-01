package cl.jscarrera.taller.qr;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.vehicle.VehicleService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class QrAccessTokenService {
    private static final SecureRandom RANDOM = new SecureRandom();
    static final String[] SECTIONS = {"maintenances", "parts", "repairs", "diagnoses", "photos", "recommendations"};

    private final QrAccessTokenRepository repository;
    private final VehicleService vehicleService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public QrAccessToken getCurrent(Long vehicleId) {
        return repository.findByVehicleIdAndRevokedAtIsNull(vehicleId)
            .orElseThrow(() -> new NotFoundException("El vehículo no tiene QR activo"));
    }

    /** Genera un QR nuevo; si ya existía uno, lo revoca. */
    @Transactional
    public QrAccessToken regenerate(Long vehicleId) {
        vehicleService.find(vehicleId);
        repository.findByVehicleIdAndRevokedAtIsNull(vehicleId).ifPresent(old -> {
            old.setActive(false);
            old.setRevokedAt(Instant.now());
            repository.saveAndFlush(old);
        });
        Map<String, Boolean> visibility = new LinkedHashMap<>();
        for (String s : SECTIONS) {
            visibility.put(s, true);
        }
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return repository.save(QrAccessToken.builder()
            .vehicleId(vehicleId)
            .publicId(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
            .visibility(visibility)
            .createdBy(currentUser.id())
            .build());
    }

    @Transactional
    public QrAccessToken updateVisibility(Long vehicleId, Map<String, Boolean> changes) {
        QrAccessToken token = getCurrent(vehicleId);
        Map<String, Boolean> merged = new LinkedHashMap<>(token.getVisibility());
        for (String s : SECTIONS) {
            if (changes.containsKey(s)) {
                merged.put(s, Boolean.TRUE.equals(changes.get(s)));
            }
        }
        token.setVisibility(merged);
        return token;
    }

    @Transactional
    public void revoke(Long vehicleId) {
        QrAccessToken token = getCurrent(vehicleId);
        token.setActive(false);
        token.setRevokedAt(Instant.now());
    }
}