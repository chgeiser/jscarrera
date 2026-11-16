package cl.jscarrera.taller.common.dto;

import java.time.LocalDateTime;

/**
 * Próxima mantención recomendada.
 */
public record MaintenanceScheduleDto(
    LocalDateTime dueDate,
    Integer dueKm,
    String serviceType,
    String description
) {}
