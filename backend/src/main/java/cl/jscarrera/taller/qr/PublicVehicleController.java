package cl.jscarrera.taller.qr;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jscarrera.taller.common.dto.PublicVehicleDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Controlador público de acceso a vehículos mediante QR.
 * Sin autenticación, con rate limiting por IP.
 * Respuestas uniformes: 404 para token inválido/desactivado (no expone diferencia).
 */
@RestController
@RequestMapping("/public/v1/vehicle")
@Tag(name = "Portal QR Público", description = "Acceso público a historial de vehículos sin autenticación")
@RequiredArgsConstructor
public class PublicVehicleController {
    private final PublicVehicleService vehicleService;

    /**
     * GET /public/v1/vehicle/{publicId}
     * Retorna datos públicos del vehículo sin PII ni información de costos.
     * 404 si el token no existe o está desactivado.
     */
    @GetMapping("/{publicId}")
    @Operation(summary = "Obtener historial público del vehículo",
        description = "Acceso sin autenticación al historial de reparación mediante token QR. " +
                      "No expone: RUT, nombre, teléfono, email, precios, costos ni márgenes.")
    public ResponseEntity<PublicVehicleDto> getPublicVehicle(@PathVariable String publicId) {
        PublicVehicleDto vehicle = vehicleService.getPublicVehicleData(publicId);

        if (vehicle == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
            .cacheControl(org.springframework.http.CacheControl.maxAge(java.time.Duration.ofSeconds(300)).mustRevalidate())
            .header("X-Robots-Tag", "noindex")
            .body(vehicle);
    }
}
