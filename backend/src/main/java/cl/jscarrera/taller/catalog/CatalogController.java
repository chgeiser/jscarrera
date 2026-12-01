package cl.jscarrera.taller.catalog;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class CatalogController {
    private static final String WRITE = "hasAuthority('CATALOG_MANAGE')";
    private static final String READ = "isAuthenticated()";
    private final CatalogService service;

    @GetMapping("/categories")
    @PreAuthorize(READ)
    public List<CatalogDtos.CategoryResponse> categories() {
        return service.listCategories();
    }

    @PostMapping("/categories")
    @PreAuthorize(WRITE)
    public CatalogDtos.CategoryResponse createCategory(@Valid @RequestBody CatalogDtos.CategoryRequest req) {
        return service.createCategory(req);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize(WRITE)
    public CatalogDtos.CategoryResponse updateCategory(@PathVariable Long id,
            @Valid @RequestBody CatalogDtos.CategoryRequest req, @RequestParam(required = false) Boolean active) {
        return service.updateCategory(id, req, active);
    }

    @GetMapping("/services")
    @PreAuthorize(READ)
    public Page<CatalogDtos.ServiceResponse> services(
            @RequestParam(required = false) String q, @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.searchServices(q, categoryId, activeOnly,
            PageRequest.of(page, Math.min(size, 100), Sort.by("name")));
    }

    @PostMapping("/services")
    @PreAuthorize(WRITE)
    public CatalogDtos.ServiceResponse createService(@Valid @RequestBody CatalogDtos.ServiceRequest req) {
        return service.createService(req);
    }

    @PutMapping("/services/{id}")
    @PreAuthorize(WRITE)
    public CatalogDtos.ServiceResponse updateService(@PathVariable Long id,
            @Valid @RequestBody CatalogDtos.ServiceRequest req) {
        return service.updateService(id, req);
    }

    @PatchMapping("/services/{id}/active")
    @PreAuthorize(WRITE)
    public CatalogDtos.ServiceResponse serviceActive(@PathVariable Long id, @RequestParam boolean value) {
        return service.setServiceActive(id, value);
    }

    @GetMapping("/parts")
    @PreAuthorize(READ)
    public Page<CatalogDtos.PartResponse> parts(
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "true") boolean activeOnly,
            @RequestParam(defaultValue = "false") boolean lowStock,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.searchParts(q, activeOnly, lowStock,
            PageRequest.of(page, Math.min(size, 100), Sort.by("name")));
    }

    @PostMapping("/parts")
    @PreAuthorize(WRITE)
    public CatalogDtos.PartResponse createPart(@Valid @RequestBody CatalogDtos.PartRequest req) {
        return service.createPart(req);
    }

    @PutMapping("/parts/{id}")
    @PreAuthorize(WRITE)
    public CatalogDtos.PartResponse updatePart(@PathVariable Long id, @Valid @RequestBody CatalogDtos.PartRequest req) {
        return service.updatePart(id, req);
    }

    @PatchMapping("/parts/{id}/active")
    @PreAuthorize(WRITE)
    public CatalogDtos.PartResponse partActive(@PathVariable Long id, @RequestParam boolean value) {
        return service.setPartActive(id, value);
    }

    @GetMapping("/parts/{id}/movements")
    @PreAuthorize(WRITE)
    public List<CatalogDtos.MovementResponse> movements(@PathVariable Long id) {
        return service.listMovements(id);
    }

    @PostMapping("/parts/{id}/movements")
    @PreAuthorize(WRITE)
    public CatalogDtos.PartResponse movement(@PathVariable Long id, @Valid @RequestBody CatalogDtos.MovementRequest req) {
        return service.registerMovement(id, req);
    }
}
