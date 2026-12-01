package cl.jscarrera.taller.workorder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {
    private final WorkOrderService service;

    @GetMapping
    @PreAuthorize("hasAuthority('ORDER_READ_ALL')")
    public Page<WorkOrderDtos.Summary> list(
            @RequestParam(required = false) WorkOrderStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(status, customerId, vehicleId,
            PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "entryAt")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ORDER_READ_ALL')")
    public WorkOrderDtos.Detail get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ORDER_CREATE')")
    public WorkOrderDtos.Detail create(@Valid @RequestBody WorkOrderDtos.CreateRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ORDER_CREATE')")
    public WorkOrderDtos.Detail update(@PathVariable Long id, @Valid @RequestBody WorkOrderDtos.UpdateRequest req) {
        return service.update(id, req);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ORDER_STATUS')")
    public WorkOrderDtos.Detail changeStatus(@PathVariable Long id, @Valid @RequestBody WorkOrderDtos.StatusRequest req) {
        return service.changeStatus(id, req);
    }

    @PostMapping("/{id}/items")
    @PreAuthorize("hasAuthority('ORDER_WORK')")
    public WorkOrderDtos.Detail addItem(@PathVariable Long id, @Valid @RequestBody WorkOrderDtos.ItemRequest req) {
        return service.addItem(id, req);
    }

    @PutMapping("/{id}/items/{itemId}")
    @PreAuthorize("hasAuthority('ORDER_WORK')")
    public WorkOrderDtos.Detail updateItem(@PathVariable Long id, @PathVariable Long itemId,
                                           @Valid @RequestBody WorkOrderDtos.ItemRequest req) {
        return service.updateItem(id, itemId, req);
    }

    @DeleteMapping("/{id}/items/{itemId}")
    @PreAuthorize("hasAuthority('ORDER_WORK')")
    public WorkOrderDtos.Detail removeItem(@PathVariable Long id, @PathVariable Long itemId) {
        return service.removeItem(id, itemId);
    }

    @PostMapping("/{id}/items/{itemId}/parts")
    @PreAuthorize("hasAuthority('ORDER_WORK')")
    public WorkOrderDtos.Detail addPart(@PathVariable Long id, @PathVariable Long itemId,
                                        @Valid @RequestBody WorkOrderDtos.PartRequest req) {
        return service.addPart(id, itemId, req);
    }

    @DeleteMapping("/{id}/items/{itemId}/parts/{partLineId}")
    @PreAuthorize("hasAuthority('ORDER_WORK')")
    public WorkOrderDtos.Detail removePart(@PathVariable Long id, @PathVariable Long itemId,
                                           @PathVariable Long partLineId) {
        return service.removePart(id, itemId, partLineId);
    }

    @PutMapping("/{id}/mechanics/{mechanicId}")
    @PreAuthorize("hasAnyAuthority('ORDER_CREATE','ORDER_WORK')")
    public WorkOrderDtos.Detail assignMechanic(@PathVariable Long id, @PathVariable Long mechanicId,
                                               @Valid @RequestBody WorkOrderDtos.MechanicRequest req) {
        return service.assignMechanic(id, mechanicId, req);
    }

    @DeleteMapping("/{id}/mechanics/{mechanicId}")
    @PreAuthorize("hasAnyAuthority('ORDER_CREATE','ORDER_WORK')")
    public WorkOrderDtos.Detail unassignMechanic(@PathVariable Long id, @PathVariable Long mechanicId) {
        return service.unassignMechanic(id, mechanicId);
    }

    @PostMapping("/{id}/charges")
    @PreAuthorize("hasAnyAuthority('ORDER_CREATE','ORDER_WORK')")
    public WorkOrderDtos.Detail addCharge(@PathVariable Long id, @Valid @RequestBody WorkOrderDtos.ChargeRequest req) {
        return service.addCharge(id, req);
    }

    @DeleteMapping("/{id}/charges/{chargeId}")
    @PreAuthorize("hasAnyAuthority('ORDER_CREATE','ORDER_WORK')")
    public WorkOrderDtos.Detail removeCharge(@PathVariable Long id, @PathVariable Long chargeId) {
        return service.removeCharge(id, chargeId);
    }
}