package cl.jscarrera.taller.vehicle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "modelos_vehiculo")
@Getter
@Setter
@NoArgsConstructor
public class VehicleModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "marca_id", nullable = false)
    private Long brandId;

    @Column(name = "nombre", nullable = false, length = 60)
    private String name;

    @Column(name = "activo", nullable = false)
    private boolean active = true;

    public VehicleModel(Long brandId, String name) {
        this.brandId = brandId;
        this.name = name;
    }
}
