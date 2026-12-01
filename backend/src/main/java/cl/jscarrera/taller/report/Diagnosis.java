package cl.jscarrera.taller.report;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "diagnoses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Diagnosis {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "mechanic_id")
    private Long mechanicId;

    @Column(columnDefinition = "TEXT")
    private String symptoms;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "obd_codes", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private JsonNode obdCodes = JsonNodeFactory.instance.arrayNode();

    @Column(columnDefinition = "TEXT")
    private String findings;

    @Column(name = "public_visible", nullable = false)
    @Builder.Default
    private boolean publicVisible = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
