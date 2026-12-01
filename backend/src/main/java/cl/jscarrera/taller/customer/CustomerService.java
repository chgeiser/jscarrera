package cl.jscarrera.taller.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.ConflictException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.common.RutUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository repository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public Page<CustomerDtos.Response> search(String q, boolean activeOnly, Pageable pageable) {
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase() + "%";
        return repository.search(pattern, activeOnly, pageable).map(CustomerDtos.Response::from);
    }

    @Transactional(readOnly = true)
    public CustomerDtos.Response get(Long id) {
        return CustomerDtos.Response.from(find(id));
    }

    @Transactional
    public CustomerDtos.Response create(CustomerDtos.Request req) {
        String rut = validRut(req.rut());
        if (repository.findByRut(rut).isPresent()) {
            throw new ConflictException("Ya existe un cliente con ese RUT");
        }
        Customer c = new Customer();
        c.setRut(rut);
        c.setCreatedBy(currentUser.id());
        apply(c, req);
        return CustomerDtos.Response.from(repository.save(c));
    }

    @Transactional
    public CustomerDtos.Response update(Long id, CustomerDtos.Request req) {
        Customer c = find(id);
        String rut = validRut(req.rut());
        repository.findByRut(rut).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw new ConflictException("Ya existe un cliente con ese RUT");
        });
        c.setRut(rut);
        apply(c, req);
        return CustomerDtos.Response.from(c);
    }

    @Transactional
    public CustomerDtos.Response setActive(Long id, boolean active) {
        Customer c = find(id);
        c.setActive(active);
        return CustomerDtos.Response.from(c);
    }

    public Customer find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Cliente no encontrado"));
    }

    private static String validRut(String rut) {
        String normalized = RutUtil.normalize(rut);
        if (normalized == null) {
            throw new BusinessException("RUT inválido");
        }
        return normalized;
    }

    private static void apply(Customer c, CustomerDtos.Request r) {
        c.setFirstName(r.firstName().trim());
        c.setLastName(r.lastName() == null ? "" : r.lastName().trim());
        c.setBusinessName(r.businessName());
        c.setPhone(r.phone());
        c.setEmail(r.email());
        c.setAddress(r.address());
        c.setCommune(r.commune());
        c.setCity(r.city());
        c.setNotes(r.notes());
    }
}
