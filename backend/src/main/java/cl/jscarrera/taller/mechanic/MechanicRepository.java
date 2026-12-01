package cl.jscarrera.taller.mechanic;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MechanicRepository extends JpaRepository<Mechanic, Long> {
    boolean existsByRut(String rut);

    boolean existsByRutAndIdNot(String rut, Long id);

    List<Mechanic> findByActiveTrueOrderByFullNameAsc();

    List<Mechanic> findAllByOrderByFullNameAsc();
}
