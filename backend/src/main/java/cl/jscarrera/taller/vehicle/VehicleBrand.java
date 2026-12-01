package cl.jscarrera.taller.vehicle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "marcas_vehiculo")
@Getter
@Setter
@NoArgsConstructor
public class VehicleBrand {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 60)
    private String name;

    @Column(name = "activo", nullable = false)
    private boolean active = true;

    public VehicleBrand(String name) {
        this.name = name;
    }
}
