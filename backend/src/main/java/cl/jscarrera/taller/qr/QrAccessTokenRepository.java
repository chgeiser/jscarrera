package cl.jscarrera.taller.qr;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface QrAccessTokenRepository extends JpaRepository<QrAccessToken, Long> {
    Optional<QrAccessToken> findByPublicIdAndActiveTrueAndRevokedAtIsNull(String publicId);

    Optional<QrAccessToken> findByVehicleIdAndRevokedAtIsNull(Long vehicleId);
}