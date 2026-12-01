package cl.jscarrera.taller.mechanic;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.*;

public final class MechanicDtos {
    private MechanicDtos() {}

    public record Request(
        @NotBlank @Size(max = 12) String rut,
        @NotBlank @Size(max = 160) String fullName,
        @Size(max = 30) String phone,
        @Email @Size(max = 160) String email,
        @Size(max = 100) String specialty,
        LocalDate hiredAt,
        @DecimalMin("0") BigDecimal hourlyCost,
        @DecimalMin("0") @DecimalMax("100") BigDecimal commissionPct,
        Long userId
    ) {}

    public record Response(Long id, Long userId, String rut, String fullName, String phone, String email,
                           String specialty, LocalDate hiredAt, BigDecimal hourlyCost, BigDecimal commissionPct,
                           boolean active) {
        static Response from(Mechanic m) {
            return new Response(m.getId(), m.getUserId(), m.getRut(), m.getFullName(), m.getPhone(), m.getEmail(),
                m.getSpecialty(), m.getHiredAt(), m.getHourlyCost(), m.getCommissionPct(), m.isActive());
        }
    }
}
