package cl.jscarrera.taller.workorder;

/**
 * Estados posibles de una orden de trabajo.
 * Máquina de estados validada en el servicio.
 */
public enum WorkOrderStatus {
    RECEIVED("Recibida"),
    PENDING_DIAGNOSIS("Pendiente de diagnóstico"),
    IN_DIAGNOSIS("En diagnóstico"),
    AWAITING_AUTHORIZATION("Esperando autorización"),
    AWAITING_PARTS("Esperando repuestos"),
    IN_REPAIR("En reparación"),
    IN_TESTING("En pruebas"),
    COMPLETED("Finalizada"),
    DELIVERED("Entregada"),
    CANCELLED("Cancelada");

    private final String displayName;

    WorkOrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
