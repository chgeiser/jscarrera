package cl.jscarrera.taller.common.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Resumen público de orden de trabajo sin precios ni costos.
 */
public record WorkOrderSummaryDto(
    String orderNumber,
    String status,
    LocalDateTime entryDate,
    LocalDateTime completedDate,
    List<String> workItems,
    String publicNotes
) {}
