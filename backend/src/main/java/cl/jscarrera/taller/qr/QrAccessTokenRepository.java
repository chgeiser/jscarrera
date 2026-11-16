package cl.jscarrera.taller.qr;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QrAccessTokenRepository extends JpaRepository<QrAccessToken, Long> {
    Optional<QrAccessToken> findByPublicIdAndActive(String publicId, Boolean active);

    Optional<QrAccessToken> findByVehicleIdAndActive(Long vehicleId, Boolean active);
}
