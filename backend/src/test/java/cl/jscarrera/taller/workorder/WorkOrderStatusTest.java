package cl.jscarrera.taller.workorder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorkOrderStatusTest {
    @Test
    void allowsForwardFlow() {
        assertTrue(WorkOrderStatus.RECEIVED.canTransitionTo(WorkOrderStatus.IN_DIAGNOSIS));
        assertTrue(WorkOrderStatus.FINISHED.canTransitionTo(WorkOrderStatus.DELIVERED));
    }

    @Test
    void closedStatesAreTerminal() {
        assertTrue(WorkOrderStatus.DELIVERED.next().isEmpty());
        assertFalse(WorkOrderStatus.RECEIVED.canTransitionTo(WorkOrderStatus.DELIVERED));
    }
}