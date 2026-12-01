package cl.jscarrera.taller.qr;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/vehicles/{vehicleId}/qr")
@PreAuthorize("hasAuthority('QR_MANAGE')")
@RequiredArgsConstructor
public class QrController {
    public record QrResponse(String publicId, boolean active, Map<String, Boolean> visibility) {
        static QrResponse from(QrAccessToken t) {
            return new QrResponse(t.getPublicId(), t.isActive(), t.getVisibility());
        }
    }

    private final QrAccessTokenService service;

    @GetMapping
    public QrResponse get(@PathVariable Long vehicleId) {
        return QrResponse.from(service.getCurrent(vehicleId));
    }

    @PostMapping
    public QrResponse generate(@PathVariable Long vehicleId) {
        return QrResponse.from(service.regenerate(vehicleId));
    }

    @PutMapping("/visibility")
    public QrResponse visibility(@PathVariable Long vehicleId, @RequestBody Map<String, Boolean> body) {
        return QrResponse.from(service.updateVisibility(vehicleId, body));
    }

    @DeleteMapping
    public ResponseEntity<Void> revoke(@PathVariable Long vehicleId) {
        service.revoke(vehicleId);
        return ResponseEntity.noContent().build();
    }
}