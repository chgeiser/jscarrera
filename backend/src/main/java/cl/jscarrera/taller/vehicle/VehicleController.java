package cl.jscarrera.taller.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
public class VehicleController {
    private final VehicleService service;

    @GetMapping
    @PreAuthorize("hasAuthority('VEHICLE_READ')")
    public Page<VehicleDtos.Response> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(q, customerId, activeOnly, PageRequest.of(page, Math.min(size, 100), Sort.by("plate")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('VEHICLE_READ')")
    public VehicleDtos.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('VEHICLE_WRITE')")
    public VehicleDtos.Response create(@Valid @RequestBody VehicleDtos.Request req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('VEHICLE_WRITE')")
    public VehicleDtos.Response update(@PathVariable Long id, @Valid @RequestBody VehicleDtos.Request req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('VEHICLE_WRITE')")
    public VehicleDtos.Response setActive(@PathVariable Long id, @RequestParam boolean value) {
        return service.setActive(id, value);
    }
}
