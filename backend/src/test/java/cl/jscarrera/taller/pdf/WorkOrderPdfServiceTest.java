package cl.jscarrera.taller.pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import cl.jscarrera.taller.customer.Customer;
import cl.jscarrera.taller.customer.CustomerService;
import cl.jscarrera.taller.vehicle.Vehicle;
import cl.jscarrera.taller.vehicle.VehicleService;
import cl.jscarrera.taller.workorder.WorkOrderDtos;
import cl.jscarrera.taller.workorder.WorkOrderService;
import cl.jscarrera.taller.workorder.WorkOrderStatus;

class WorkOrderPdfServiceTest {

    @Test
    void rendersPdfDocument() {
        WorkOrderService orders = mock(WorkOrderService.class);
        CustomerService customers = mock(CustomerService.class);
        VehicleService vehicles = mock(VehicleService.class);

        var summary = new WorkOrderDtos.Summary(1L, 15L, 2L, 3L, WorkOrderStatus.IN_REPAIR, "En reparación",
            Instant.now(), null, null, new BigDecimal("14280.00"));
        var part = new WorkOrderDtos.PartResponse(1L, 1L, 5L, "Filtro de aceite", new BigDecimal("1"),
            new BigDecimal("4000"), new BigDecimal("2500"), true);
        var item = new WorkOrderDtos.ItemResponse(1L, null, null, "Cambio de aceite", null, null, null, 30,
            new BigDecimal("8000"), BigDecimal.ZERO, true, List.of(part));
        var detail = new WorkOrderDtos.Detail(summary, 90000, "1/2", "Ruido", null, null, BigDecimal.ZERO,
            new BigDecimal("19"), new BigDecimal("8000"), new BigDecimal("4000"), List.of(item), List.of(),
            List.of(), List.of(), List.of(), BigDecimal.ZERO);
        when(orders.get(1L)).thenReturn(detail);
        when(customers.find(2L)).thenReturn(Customer.builder().rut("12345678-5").firstName("Ana").lastName("Soto").build());
        when(vehicles.find(3L)).thenReturn(Vehicle.builder().plate("ABCD12").brand("Kia").model("Rio").build());

        byte[] pdf = new WorkOrderPdfService(orders, customers, vehicles).render(1L);

        assertEquals("%PDF", new String(pdf, 0, 4));
        assertTrue(pdf.length > 500);
    }
}
