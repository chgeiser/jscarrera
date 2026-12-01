package cl.jscarrera.taller.vehicle;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/vehicle-catalog")
@RequiredArgsConstructor
public class VehicleCatalogController {
    public record NameRequest(@NotBlank @Size(max = 60) String name) {}

    private final VehicleCatalogService service;

    @GetMapping("/brands")
    @PreAuthorize("hasAuthority('VEHICLE_READ')")
    public List<VehicleCatalogService.Item> brands() {
        return service.listBrands(true);
    }

    @GetMapping("/brands/{brandId}/models")
    @PreAuthorize("hasAuthority('VEHICLE_READ')")
    public List<VehicleCatalogService.Item> models(@PathVariable Long brandId) {
        return service.listModels(brandId, true);
    }

    @GetMapping("/admin/brands")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public List<VehicleCatalogService.Item> adminBrands() {
        return service.listBrands(false);
    }

    @PostMapping("/admin/brands")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public VehicleCatalogService.Item createBrand(@Valid @RequestBody NameRequest req) {
        return service.createBrand(req.name());
    }

    @PutMapping("/admin/brands/{id}")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public VehicleCatalogService.Item renameBrand(@PathVariable Long id, @Valid @RequestBody NameRequest req) {
        return service.renameBrand(id, req.name());
    }

    @PatchMapping("/admin/brands/{id}/active")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public VehicleCatalogService.Item setBrandActive(@PathVariable Long id, @RequestParam boolean value) {
        return service.setBrandActive(id, value);
    }

    @GetMapping("/admin/brands/{brandId}/models")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public List<VehicleCatalogService.Item> adminModels(@PathVariable Long brandId) {
        return service.listModels(brandId, false);
    }

    @PostMapping("/admin/brands/{brandId}/models")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public VehicleCatalogService.Item createModel(@PathVariable Long brandId, @Valid @RequestBody NameRequest req) {
        return service.createModel(brandId, req.name());
    }

    @PutMapping("/admin/models/{id}")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public VehicleCatalogService.Item renameModel(@PathVariable Long id, @Valid @RequestBody NameRequest req) {
        return service.renameModel(id, req.name());
    }

    @PatchMapping("/admin/models/{id}/active")
    @PreAuthorize("hasAuthority('CATALOG_MANAGE')")
    public VehicleCatalogService.Item setModelActive(@PathVariable Long id, @RequestParam boolean value) {
        return service.setModelActive(id, value);
    }
}
