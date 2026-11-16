package cl.jscarrera.taller.settings.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "workshop_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkshopSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String key;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String value;

    @Column
    private String description;
}
