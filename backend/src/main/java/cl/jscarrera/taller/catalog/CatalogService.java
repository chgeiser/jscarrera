package cl.jscarrera.taller.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.catalog.CatalogRepositories.*;
import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.ConflictException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import lombok.RequiredArgsConstructor;

/** Catálogo (categorías, servicios, repuestos) e inventario con movimientos. */
@Service
@RequiredArgsConstructor
public class CatalogService {
    private final WorkCategoryRepository categories;
    private final WorkServiceRepository services;
    private final SparePartRepository parts;
    private final InventoryMovementRepository movements;
    private final CurrentUser currentUser;

    private static String like(String q) {
        return q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase() + "%";
    }

    // ---- categorías ----
    @Transactional(readOnly = true)
    public List<CatalogDtos.CategoryResponse> listCategories() {
        return categories.findAllByOrderByNameAsc().stream().map(CatalogDtos.CategoryResponse::from).toList();
    }

    @Transactional
    public CatalogDtos.CategoryResponse createCategory(CatalogDtos.CategoryRequest req) {
        if (categories.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("La categoría ya existe");
        }
        return CatalogDtos.CategoryResponse.from(categories.save(WorkCategory.builder().name(req.name().trim()).build()));
    }

    @Transactional
    public CatalogDtos.CategoryResponse updateCategory(Long id, CatalogDtos.CategoryRequest req, Boolean active) {
        WorkCategory c = categories.findById(id).orElseThrow(() -> new NotFoundException("Categoría no encontrada"));
        if (categories.existsByNameIgnoreCaseAndIdNot(req.name().trim(), id)) {
            throw new ConflictException("La categoría ya existe");
        }
        c.setName(req.name().trim());
        if (active != null) {
            c.setActive(active);
        }
        return CatalogDtos.CategoryResponse.from(c);
    }

    // ---- servicios ----
    @Transactional(readOnly = true)
    public Page<CatalogDtos.ServiceResponse> searchServices(String q, Long categoryId, boolean activeOnly,
                                                            Pageable pageable) {
        return services.search(like(q), categoryId, activeOnly, pageable).map(CatalogDtos.ServiceResponse::from);
    }

    @Transactional(readOnly = true)
    public WorkService findService(Long id) {
        return services.findById(id).orElseThrow(() -> new NotFoundException("Servicio no encontrado"));
    }

    @Transactional
    public CatalogDtos.ServiceResponse createService(CatalogDtos.ServiceRequest req) {
        if (services.existsByCodeIgnoreCase(req.code().trim())) {
            throw new ConflictException("Ya existe un servicio con ese código");
        }
        WorkService s = new WorkService();
        applyService(s, req);
        return CatalogDtos.ServiceResponse.from(services.save(s));
    }

    @Transactional
    public CatalogDtos.ServiceResponse updateService(Long id, CatalogDtos.ServiceRequest req) {
        WorkService s = findService(id);
        if (services.existsByCodeIgnoreCaseAndIdNot(req.code().trim(), id)) {
            throw new ConflictException("Ya existe un servicio con ese código");
        }
        applyService(s, req);
        return CatalogDtos.ServiceResponse.from(s);
    }

    @Transactional
    public CatalogDtos.ServiceResponse setServiceActive(Long id, boolean value) {
        WorkService s = findService(id);
        s.setActive(value);
        return CatalogDtos.ServiceResponse.from(s);
    }

    private void applyService(WorkService s, CatalogDtos.ServiceRequest r) {
        categories.findById(r.categoryId()).orElseThrow(() -> new NotFoundException("Categoría no encontrada"));
        s.setCategoryId(r.categoryId());
        s.setCode(r.code().trim().toUpperCase());
        s.setName(r.name().trim());
        s.setDescription(r.description());
        s.setEstimatedMinutes(r.estimatedMinutes() == null ? 0 : r.estimatedMinutes());
        s.setLaborPrice(r.laborPrice() == null ? BigDecimal.ZERO : r.laborPrice());
        s.setEstimatedCost(r.estimatedCost() == null ? BigDecimal.ZERO : r.estimatedCost());
    }

    // ---- repuestos ----
    @Transactional(readOnly = true)
    public Page<CatalogDtos.PartResponse> searchParts(String q, boolean activeOnly, boolean lowStock,
                                                      Pageable pageable) {
        return parts.search(like(q), activeOnly, lowStock, pageable).map(CatalogDtos.PartResponse::from);
    }

    @Transactional(readOnly = true)
    public SparePart findPart(Long id) {
        return parts.findById(id).orElseThrow(() -> new NotFoundException("Repuesto no encontrado"));
    }

    @Transactional
    public CatalogDtos.PartResponse createPart(CatalogDtos.PartRequest req) {
        if (parts.existsBySkuIgnoreCase(req.sku().trim())) {
            throw new ConflictException("Ya existe un repuesto con ese SKU");
        }
        SparePart p = new SparePart();
        applyPart(p, req);
        return CatalogDtos.PartResponse.from(parts.save(p));
    }

    @Transactional
    public CatalogDtos.PartResponse updatePart(Long id, CatalogDtos.PartRequest req) {
        SparePart p = findPart(id);
        if (parts.existsBySkuIgnoreCaseAndIdNot(req.sku().trim(), id)) {
            throw new ConflictException("Ya existe un repuesto con ese SKU");
        }
        applyPart(p, req);
        return CatalogDtos.PartResponse.from(p);
    }

    @Transactional
    public CatalogDtos.PartResponse setPartActive(Long id, boolean value) {
        SparePart p = findPart(id);
        p.setActive(value);
        return CatalogDtos.PartResponse.from(p);
    }

    private void applyPart(SparePart p, CatalogDtos.PartRequest r) {
        p.setSku(r.sku().trim().toUpperCase());
        p.setName(r.name().trim());
        p.setBrand(r.brand());
        p.setUnitCost(r.unitCost() == null ? BigDecimal.ZERO : r.unitCost());
        p.setUnitPrice(r.unitPrice() == null ? BigDecimal.ZERO : r.unitPrice());
        p.setMinStock(r.minStock() == null ? BigDecimal.ZERO : r.minStock());
    }

    // ---- inventario ----
    @Transactional(readOnly = true)
    public List<CatalogDtos.MovementResponse> listMovements(Long partId) {
        findPart(partId);
        return movements.findTop50ByPartIdOrderByCreatedAtDescIdDesc(partId).stream()
            .map(CatalogDtos.MovementResponse::from).toList();
    }

    @Transactional
    public CatalogDtos.PartResponse registerMovement(Long partId, CatalogDtos.MovementRequest req) {
        SparePart p = findPart(partId);
        BigDecimal qty = req.quantity();
        if (qty.signum() == 0) {
            throw new BusinessException("La cantidad no puede ser cero");
        }
        if (!"ADJUST".equals(req.type()) && qty.signum() < 0) {
            throw new BusinessException("La cantidad debe ser positiva");
        }
        BigDecimal delta = "OUT".equals(req.type()) ? qty.negate() : qty;
        if ("IN".equals(req.type()) && req.unitCost() != null) {
            p.setUnitCost(req.unitCost());
        }
        applyStock(p, delta, req.type(), req.unitCost(), null, req.reason());
        return CatalogDtos.PartResponse.from(p);
    }

    /** Descuenta stock por consumo en una OT (falla si no alcanza). */
    @Transactional
    public void consume(Long partId, BigDecimal quantity, Long orderId, String reason) {
        SparePart p = findPart(partId);
        applyStock(p, quantity.negate(), "OUT", p.getUnitCost(), orderId, reason);
    }

    /** Devuelve stock al quitar un repuesto de una OT. */
    @Transactional
    public void restore(Long partId, BigDecimal quantity, Long orderId, String reason) {
        SparePart p = findPart(partId);
        applyStock(p, quantity, "IN", p.getUnitCost(), orderId, reason);
    }

    private void applyStock(SparePart p, BigDecimal delta, String type, BigDecimal unitCost, Long orderId,
                            String reason) {
        BigDecimal next = p.getStock().add(delta);
        if (next.signum() < 0) {
            throw new BusinessException("Stock insuficiente de " + p.getName() + " (disponible: " + p.getStock() + ")");
        }
        p.setStock(next);
        movements.save(InventoryMovement.builder().partId(p.getId()).type(type)
            .quantity("ADJUST".equals(type) ? delta : delta.abs())
            .unitCost(unitCost).orderId(orderId).reason(reason).createdBy(currentUser.id()).build());
    }
}
