package cl.jscarrera.taller.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.customer.Customer;
import cl.jscarrera.taller.customer.CustomerService;

class VehicleServiceTest {
    private final VehicleRepository repository = mock(VehicleRepository.class);
    private final CustomerService customers = mock(CustomerService.class);
    private final CurrentUser currentUser = mock(CurrentUser.class);
    private final VehicleService service = new VehicleService(repository, customers, currentUser);

    @Test
    void createsAndUpdatesVehicleDetails() {
        Customer customer = mock(Customer.class);
        when(customer.isActive()).thenReturn(true);
        when(customers.find(1L)).thenReturn(customer);
        when(repository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var request = new VehicleDtos.Request(1L, "ABCD12", "Toyota", "Yaris", 2020, null,
            null, " chasis123 ", "MOTOR123", "Gasolina", "1.5 L", null, 1000, null, "Rojo");

        var created = service.create(request);
        assertThat(created.vin()).isEqualTo("CHASIS123");
        assertThat(created.engineNumber()).isEqualTo("MOTOR123");
        assertThat(created.fuel()).isEqualTo("Gasolina");
        assertThat(created.displacement()).isEqualTo("1.5 L");
        assertThat(created.color()).isEqualTo("Rojo");

        Vehicle existing = new Vehicle();
        when(repository.findById(2L)).thenReturn(Optional.of(existing));
        assertThat(service.update(2L, request).color()).isEqualTo("Rojo");
        assertThat(existing.getColor()).isEqualTo("Rojo");
    }
}
