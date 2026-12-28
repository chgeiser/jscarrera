package cl.jscarrera.taller.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.ConflictException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.customer.CustomerService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VehicleService {
    private final VehicleRepository repository;
    private final CustomerService customerService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public Page<VehicleDtos.Response> search(String q, Long customerId, boolean activeOnly, Pageable pageable) {
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase() + "%";
        return repository.search(pattern, customerId, activeOnly, pageable).map(VehicleDtos.Response::from);
    }

    @Transactional(readOnly = true)
    public VehicleDtos.Response get(Long id) {
        return VehicleDtos.Response.from(find(id));
    }

    @Transactional
    public VehicleDtos.Response create(VehicleDtos.Request req) {
        Vehicle v = new Vehicle();
        v.setCreatedBy(currentUser.id());
        apply(v, req, 0L);
        return VehicleDtos.Response.from(repository.save(v));
    }

    @Transactional
    public VehicleDtos.Response update(Long id, VehicleDtos.Request req) {
        Vehicle v = find(id);
        apply(v, req, id);
        return VehicleDtos.Response.from(v);
    }

    @Transactional
    public VehicleDtos.Response setActive(Long id, boolean active) {
        Vehicle v = find(id);
        if (active && !v.isActive()) {
            assertUnique(v.getPlate(), v.getVin(), id);
        }
        v.setActive(active);
        return VehicleDtos.Response.from(v);
    }

    public Vehicle find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Vehículo no encontrado"));
    }

    private void apply(Vehicle v, VehicleDtos.Request r, Long selfId) {
        if (!customerService.find(r.customerId()).isActive()) {
            throw new BusinessException("El cliente está inactivo");
        }
        String plate = r.plate().replaceAll("[\\s-]", "").toUpperCase();
        String vin = r.vin() == null || r.vin().isBlank() ? null : r.vin().trim().toUpperCase();
        if (v.isActive()) {
            assertUnique(plate, vin, selfId);
        }
        v.setCustomerId(r.customerId());
        v.setPlate(plate);
        v.setBrand(r.brand().trim());
        v.setModel(r.model().trim());
        v.setYear(r.year() == null ? null : r.year().shortValue());
        v.setVersion(r.version());
        v.setVehicleType(r.vehicleType());
        v.setVin(vin);
        v.setEngineNumber(r.engineNumber());
        v.setFuel(r.fuel());
        v.setDisplacement(r.displacement());
        v.setColor(r.color());
        v.setTransmission(r.transmission());
        v.setMileage(r.mileage() == null ? v.getMileage() : r.mileage());
        v.setNotes(r.notes());
    }

    private void assertUnique(String plate, String vin, Long selfId) {
        if (repository.existsByPlateIgnoreCaseAndActiveTrueAndIdNot(plate, selfId)) {
            throw new ConflictException("Ya existe un vehículo activo con esa patente");
        }
        if (vin != null && repository.existsByVinIgnoreCaseAndActiveTrueAndIdNot(vin, selfId)) {
            throw new ConflictException("Ya existe un vehículo activo con ese VIN");
        }
    }
}
