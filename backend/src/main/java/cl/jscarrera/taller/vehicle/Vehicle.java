package cl.jscarrera.taller.vehicle;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vehicle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 10)
    private String plate;

    @Column(nullable = false, length = 60)
    private String brand;

    @Column(nullable = false, length = 60)
    private String model;

    private Short year;

    @Column(length = 80)
    private String version;

    @Column(name = "vehicle_type", length = 40)
    private String vehicleType;

    @Column(length = 25)
    private String vin;

    @Column(name = "engine_number", length = 40)
    private String engineNumber;

    @Column(length = 30)
    private String fuel;

    @Column(length = 20)
    private String displacement;

    @Column(length = 40)
    private String color;

    @Column(length = 30)
    private String transmission;

    @Column(nullable = false)
    @Builder.Default
    private int mileage = 0;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "created_by")
    private Long createdBy;

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
