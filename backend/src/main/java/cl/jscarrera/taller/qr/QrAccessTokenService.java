package cl.jscarrera.taller.qr;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Servicio de gestión de tokens QR públicos.
 * Genera IDs opacos de 128 bits (base64url) sin relación con IDs de BD.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class QrAccessTokenService {
    private static final int TOKEN_BYTES = 16; // 128 bits
    private static final SecureRandom RANDOM = new SecureRandom();

    private final QrAccessTokenRepository repository;

    /**
     * Genera un nuevo token QR para un vehículo.
     * Si ya existe, lo desactiva y crea uno nuevo (regeneración).
     */
    public QrAccessToken generateOrRegenerate(Long vehicleId, String createdBy) {
        // Desactivar token anterior si existe
        repository.findByVehicleIdAndActive(vehicleId, true)
            .ifPresent(token -> {
                token.setActive(false);
                repository.save(token);
            });

        // Generar nuevo token único
        String publicId = generateSecureToken();
        QrAccessToken token = QrAccessToken.builder()
            .publicId(publicId)
            .vehicleId(vehicleId)
            .active(true)
            .createdBy(createdBy)
            .build();

        return repository.save(token);
    }

    /**
     * Obtiene un token activo por su ID público.
     * Retorna empty si el token no existe o está desactivado.
     */
    public Optional<QrAccessToken> getActive(String publicId) {
        return repository.findByPublicIdAndActive(publicId, true);
    }

    /**
     * Desactiva un token (sin borrarlo para auditoría).
     */
    public void deactivate(Long tokenId) {
        repository.findById(tokenId).ifPresent(token -> {
            token.setActive(false);
            repository.save(token);
        });
    }

    /**
     * Actualiza la visibilidad de secciones en el token.
     */
    public QrAccessToken updateVisibility(Long tokenId, java.util.Map<String, Boolean> visibility) {
        return repository.findById(tokenId)
            .map(token -> {
                token.setVisibility(visibility);
                return repository.save(token);
            })
            .orElseThrow(() -> new IllegalArgumentException("Token no encontrado"));
    }

    private static String generateSecureToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
