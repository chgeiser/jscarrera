package cl.jscarrera.taller.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CustomerDtos {
    private CustomerDtos() {}

    public record Request(
        @NotBlank @Size(max = 12) String rut,
        @NotBlank @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        @Size(max = 160) String businessName,
        @Size(max = 30) String phone,
        @Email @Size(max = 160) String email,
        @Size(max = 200) String address,
        @Size(max = 80) String commune,
        @Size(max = 80) String city,
        String notes
    ) {}

    public record Response(
        Long id, String rut, String firstName, String lastName, String businessName, String phone,
        String email, String address, String commune, String city, String notes, boolean active
    ) {
        static Response from(Customer c) {
            return new Response(c.getId(), c.getRut(), c.getFirstName(), c.getLastName(), c.getBusinessName(),
                c.getPhone(), c.getEmail(), c.getAddress(), c.getCommune(), c.getCity(), c.getNotes(), c.isActive());
        }
    }
}
