package cl.jscarrera.taller.mechanic;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/mechanics")
@RequiredArgsConstructor
public class MechanicController {
    private final MechanicService service;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<MechanicDtos.Response> list(@RequestParam(defaultValue = "true") boolean activeOnly) {
        return service.list(activeOnly);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MECHANIC_MANAGE')")
    public MechanicDtos.Response create(@Valid @RequestBody MechanicDtos.Request req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MECHANIC_MANAGE')")
    public MechanicDtos.Response update(@PathVariable Long id, @Valid @RequestBody MechanicDtos.Request req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('MECHANIC_MANAGE')")
    public MechanicDtos.Response setActive(@PathVariable Long id, @RequestParam boolean value) {
        return service.setActive(id, value);
    }
}
