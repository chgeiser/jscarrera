package cl.jscarrera.taller.catalog;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.*;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record CategoryRequest(@NotBlank @Size(max = 100) String name) {}

    public record CategoryResponse(Long id, String name, boolean active) {
        static CategoryResponse from(WorkCategory c) {
            return new CategoryResponse(c.getId(), c.getName(), c.isActive());
        }
    }

    public record ServiceRequest(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        String description,
        @Min(0) Integer estimatedMinutes,
        @DecimalMin("0") BigDecimal laborPrice,
        @DecimalMin("0") BigDecimal estimatedCost
    ) {}

    public record ServiceResponse(Long id, Long categoryId, String code, String name, String description,
                                  int estimatedMinutes, BigDecimal laborPrice, BigDecimal estimatedCost,
                                  boolean active) {
        static ServiceResponse from(WorkService s) {
            return new ServiceResponse(s.getId(), s.getCategoryId(), s.getCode(), s.getName(), s.getDescription(),
                s.getEstimatedMinutes(), s.getLaborPrice(), s.getEstimatedCost(), s.isActive());
        }
    }

    public record PartRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 160) String name,
        @Size(max = 80) String brand,
        @DecimalMin("0") BigDecimal unitCost,
        @DecimalMin("0") BigDecimal unitPrice,
        @DecimalMin("0") BigDecimal minStock
    ) {}

    public record PartResponse(Long id, String sku, String name, String brand, BigDecimal unitCost,
                               BigDecimal unitPrice, BigDecimal stock, BigDecimal minStock, boolean active,
                               boolean lowStock) {
        static PartResponse from(SparePart p) {
            return new PartResponse(p.getId(), p.getSku(), p.getName(), p.getBrand(), p.getUnitCost(),
                p.getUnitPrice(), p.getStock(), p.getMinStock(), p.isActive(),
                p.getStock().compareTo(p.getMinStock()) <= 0);
        }
    }

    /** IN suma, OUT resta; ADJUST fija la cantidad con signo (positivo o negativo). */
    public record MovementRequest(
        @NotBlank @Pattern(regexp = "IN|OUT|ADJUST") String type,
        @NotNull BigDecimal quantity,
        @DecimalMin("0") BigDecimal unitCost,
        @Size(max = 200) String reason
    ) {}

    public record MovementResponse(Long id, String type, BigDecimal quantity, BigDecimal unitCost, Long orderId,
                                   String reason, Instant createdAt) {
        static MovementResponse from(InventoryMovement m) {
            return new MovementResponse(m.getId(), m.getType(), m.getQuantity(), m.getUnitCost(), m.getOrderId(),
                m.getReason(), m.getCreatedAt());
        }
    }
}
