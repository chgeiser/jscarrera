package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkOrderPartRepository extends JpaRepository<WorkOrderPart, Long> {
    List<WorkOrderPart> findByItemIdInOrderByIdAsc(Collection<Long> itemIds);

    List<WorkOrderPart> findByItemId(Long itemId);

    @Query("""
        SELECT COALESCE(SUM(p.quantity * p.salePrice), 0) FROM WorkOrderPart p
        WHERE p.itemId IN (SELECT i.id FROM WorkOrderItem i WHERE i.orderId = :orderId)
        """)
    BigDecimal sumSale(@Param("orderId") Long orderId);
}
