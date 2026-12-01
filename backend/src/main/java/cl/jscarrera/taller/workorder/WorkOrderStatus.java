package cl.jscarrera.taller.workorder;

import java.util.EnumSet;
import java.util.Set;

/** Estados de la orden (alineados con el CHECK de work_orders) y sus transiciones permitidas. */
public enum WorkOrderStatus {
    RECEIVED("Recibida"),
    PENDING_DIAGNOSIS("Pendiente de diagnóstico"),
    IN_DIAGNOSIS("En diagnóstico"),
    AWAITING_APPROVAL("Esperando aprobación"),
    AWAITING_PARTS("Esperando repuestos"),
    IN_REPAIR("En reparación"),
    IN_TESTING("En pruebas"),
    FINISHED("Finalizada"),
    DELIVERED("Entregada"),
    CANCELLED("Cancelada");

    private final String displayName;

    WorkOrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Set<WorkOrderStatus> next() {
        return switch (this) {
            case RECEIVED -> EnumSet.of(PENDING_DIAGNOSIS, IN_DIAGNOSIS, CANCELLED);
            case PENDING_DIAGNOSIS -> EnumSet.of(IN_DIAGNOSIS, CANCELLED);
            case IN_DIAGNOSIS -> EnumSet.of(AWAITING_APPROVAL, IN_REPAIR, CANCELLED);
            case AWAITING_APPROVAL -> EnumSet.of(IN_REPAIR, CANCELLED);
            case IN_REPAIR -> EnumSet.of(AWAITING_PARTS, IN_TESTING, CANCELLED);
            case AWAITING_PARTS -> EnumSet.of(IN_REPAIR, CANCELLED);
            case IN_TESTING -> EnumSet.of(IN_REPAIR, FINISHED);
            case FINISHED -> EnumSet.of(DELIVERED, IN_REPAIR);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(WorkOrderStatus.class);
        };
    }

    public boolean canTransitionTo(WorkOrderStatus target) {
        return next().contains(target);
    }

    public boolean isClosed() {
        return this == DELIVERED || this == CANCELLED;
    }
}