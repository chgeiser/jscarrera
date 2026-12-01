package cl.jscarrera.taller.report;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "technical_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TechnicalReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "template_id")
    private Long templateId;

    @Column(name = "mechanic_id")
    private Long mechanicId;

    @Column(name = "report_type", nullable = false, length = 60)
    private String reportType;

    private Integer mileage;

    @Column(name = "performed_on", nullable = false)
    @Builder.Default
    private LocalDate performedOn = LocalDate.now();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private JsonNode measurements = JsonNodeFactory.instance.arrayNode();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "components_checked", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private JsonNode componentsChecked = JsonNodeFactory.instance.arrayNode();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "components_replaced", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private JsonNode componentsReplaced = JsonNodeFactory.instance.arrayNode();

    @Column(columnDefinition = "TEXT")
    private String recommendations;

    @Column(name = "mechanic_notes", columnDefinition = "TEXT")
    private String mechanicNotes;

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
