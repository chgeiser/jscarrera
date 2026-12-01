package cl.jscarrera.taller.customer;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByRut(String rut);

    @Query("""
        SELECT c FROM Customer c
        WHERE (:activeOnly = false OR c.active = true)
          AND (:q IS NULL OR lower(c.rut) LIKE :q OR lower(c.firstName) LIKE :q OR lower(c.lastName) LIKE :q
               OR lower(c.businessName) LIKE :q OR lower(c.phone) LIKE :q OR lower(c.email) LIKE :q)
        """)
    Page<Customer> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly, Pageable pageable);
}
