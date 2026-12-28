package cl.jscarrera.taller.vehicle;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class VehicleDtos {
    private VehicleDtos() {}

    public record Request(
        @NotNull Long customerId,
        @NotBlank @Size(max = 10) String plate,
        @NotBlank @Size(max = 60) String brand,
        @NotBlank @Size(max = 60) String model,
        @Min(1900) @Max(2100) Integer year,
        @Size(max = 80) String version,
        @Size(max = 40) String vehicleType,
        @Size(max = 25) String vin,
        @Size(max = 40) String engineNumber,
        @Size(max = 30) String fuel,
        @Size(max = 20) String displacement,
        @Size(max = 30) String transmission,
        @Min(0) Integer mileage,
        String notes,
        @Size(max = 40) String color
    ) {}

    public record Response(
        Long id, Long customerId, String plate, String brand, String model, Integer year, String version,
        String vehicleType, String vin, String engineNumber, String fuel, String displacement,
        String transmission, int mileage, String notes, boolean active, String color
    ) {
        static Response from(Vehicle v) {
            return new Response(v.getId(), v.getCustomerId(), v.getPlate(), v.getBrand(), v.getModel(),
                v.getYear() == null ? null : v.getYear().intValue(), v.getVersion(), v.getVehicleType(),
                v.getVin(), v.getEngineNumber(), v.getFuel(), v.getDisplacement(), v.getTransmission(),
                v.getMileage(), v.getNotes(), v.isActive(), v.getColor());
        }
    }
}
