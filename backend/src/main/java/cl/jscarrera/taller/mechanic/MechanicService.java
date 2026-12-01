package cl.jscarrera.taller.mechanic;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.ConflictException;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.common.RutUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MechanicService {
    private final MechanicRepository repository;

    @Transactional(readOnly = true)
    public List<MechanicDtos.Response> list(boolean activeOnly) {
        return (activeOnly ? repository.findByActiveTrueOrderByFullNameAsc() : repository.findAllByOrderByFullNameAsc())
            .stream().map(MechanicDtos.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public Mechanic find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Mecánico no encontrado"));
    }

    @Transactional
    public MechanicDtos.Response create(MechanicDtos.Request req) {
        String rut = validRut(req.rut());
        if (repository.existsByRut(rut)) {
            throw new ConflictException("Ya existe un mecánico con ese RUT");
        }
        Mechanic m = new Mechanic();
        m.setRut(rut);
        apply(m, req);
        return MechanicDtos.Response.from(repository.save(m));
    }

    @Transactional
    public MechanicDtos.Response update(Long id, MechanicDtos.Request req) {
        Mechanic m = find(id);
        String rut = validRut(req.rut());
        if (repository.existsByRutAndIdNot(rut, id)) {
            throw new ConflictException("Ya existe un mecánico con ese RUT");
        }
        m.setRut(rut);
        apply(m, req);
        return MechanicDtos.Response.from(m);
    }

    @Transactional
    public MechanicDtos.Response setActive(Long id, boolean value) {
        Mechanic m = find(id);
        m.setActive(value);
        return MechanicDtos.Response.from(m);
    }

    private static String validRut(String rut) {
        String normalized = RutUtil.normalize(rut);
        if (normalized == null) {
            throw new BusinessException("RUT inválido");
        }
        return normalized;
    }

    private static void apply(Mechanic m, MechanicDtos.Request r) {
        m.setFullName(r.fullName().trim());
        m.setPhone(r.phone());
        m.setEmail(r.email());
        m.setSpecialty(r.specialty());
        m.setHiredAt(r.hiredAt());
        m.setHourlyCost(r.hourlyCost() == null ? BigDecimal.ZERO : r.hourlyCost());
        m.setCommissionPct(r.commissionPct() == null ? BigDecimal.ZERO : r.commissionPct());
        m.setUserId(r.userId());
    }
}
