package cl.jscarrera.taller.common.dto;

import java.time.LocalDateTime;

/**
 * Estado actual del vehículo sin información de costos.
 */
public record VehicleStatusDto(
    String currentOrderStatus,
    String description,
    LocalDateTime statusChangedAt,
    String estimatedDelivery
) {}
