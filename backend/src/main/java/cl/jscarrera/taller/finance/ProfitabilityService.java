package cl.jscarrera.taller.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.finance.FinanceDtos.OrderProfitability;
import cl.jscarrera.taller.finance.FinanceDtos.Summary;
import lombok.RequiredArgsConstructor;

/**
 * Regla financiera: ingreso = total facturado de la orden (devengado); costo = repuestos + mano de obra +
 * costos extra de la orden; utilidad = ingreso - costo. Los pagos solo determinan saldo y caja.
 */
@Service
@RequiredArgsConstructor
public class ProfitabilityService {
    public static final ZoneId ZONE = ZoneId.of("America/Santiago");

    private static final String ROWS = """
        SELECT o.id, o.number, o.status, o.total_billed, o.tax_rate,
          COALESCE((SELECT SUM(p.quantity * p.cost_price) FROM work_order_parts p
                    JOIN work_order_items i ON i.id = p.item_id WHERE i.order_id = o.id), 0) AS parts_cost,
          COALESCE((SELECT SUM(i.labor_cost) FROM work_order_items i WHERE i.order_id = o.id), 0) AS labor_cost,
          COALESCE((SELECT SUM(c.amount) FROM work_order_charges c
                    WHERE c.order_id = o.id AND c.kind = 'COST'), 0) AS extra_cost,
          COALESCE((SELECT SUM(m.commission_amount) FROM work_order_mechanics m WHERE m.order_id = o.id), 0) AS commissions,
          COALESCE((SELECT SUM(pay.amount) FROM payments pay WHERE pay.order_id = o.id), 0) AS paid
        FROM work_orders o
        """;

    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public OrderProfitability forOrder(Long orderId) {
        List<OrderProfitability> rows = jdbc.query(ROWS + " WHERE o.id = ?", (rs, n) -> map(rs), orderId);
        if (rows.isEmpty()) {
            throw new NotFoundException("Orden no encontrada");
        }
        return rows.get(0);
    }

    @Transactional(readOnly = true)
    public List<OrderProfitability> delivered(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessException("El rango de fechas es inválido");
        }
        return jdbc.query(ROWS + " WHERE o.status = 'DELIVERED' AND o.delivered_at >= ? AND o.delivered_at < ? ORDER BY o.number",
            (rs, n) -> map(rs), java.sql.Timestamp.from(start(from)), java.sql.Timestamp.from(end(to)));
    }

    public static java.time.Instant start(LocalDate d) {
        return d.atStartOfDay(ZONE).toInstant();
    }

    public static java.time.Instant end(LocalDate d) {
        return d.plusDays(1).atStartOfDay(ZONE).toInstant();
    }

    @Transactional(readOnly = true)
    public Summary summary(LocalDate from, LocalDate to) {
        List<OrderProfitability> delivered = delivered(from, to);
        var start = start(from);
        var end = end(to);

        BigDecimal revenue = delivered.stream().map(OrderProfitability::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costs = delivered.stream().map(OrderProfitability::totalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expenses = scalar("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE expense_date BETWEEN ? AND ?",
            java.sql.Date.valueOf(from), java.sql.Date.valueOf(to));
        BigDecimal cash = scalar("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE paid_at >= ? AND paid_at < ?",
            java.sql.Timestamp.from(start), java.sql.Timestamp.from(end));
        BigDecimal receivables = scalar("""
            SELECT COALESCE(SUM(o.total_billed - COALESCE((SELECT SUM(p.amount) FROM payments p
                                                            WHERE p.order_id = o.id), 0)), 0)
            FROM work_orders o WHERE o.status IN ('FINISHED','DELIVERED')
            """);
        BigDecimal gross = revenue.subtract(costs);
        return new Summary(from, to, delivered.size(), revenue, costs, gross, expenses,
            gross.subtract(expenses), cash, receivables);
    }

    private BigDecimal scalar(String sql, Object... args) {
        BigDecimal v = jdbc.queryForObject(sql, BigDecimal.class, args);
        return v == null ? BigDecimal.ZERO : v;
    }

    private static OrderProfitability map(java.sql.ResultSet rs) throws java.sql.SQLException {
        BigDecimal revenue = rs.getBigDecimal("total_billed");
        BigDecimal rate = rs.getBigDecimal("tax_rate");
        BigDecimal net = revenue.multiply(BigDecimal.valueOf(100))
            .divide(rate.add(BigDecimal.valueOf(100)), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal parts = rs.getBigDecimal("parts_cost");
        BigDecimal labor = rs.getBigDecimal("labor_cost");
        BigDecimal extra = rs.getBigDecimal("extra_cost");
        BigDecimal cost = parts.add(labor).add(extra);
        BigDecimal profit = revenue.subtract(cost);
        BigDecimal paid = rs.getBigDecimal("paid");
        return new OrderProfitability(rs.getLong("id"), rs.getLong("number"), rs.getString("status"), net,
            revenue.subtract(net), revenue, parts, labor, extra, cost, profit,
            FinanceDtos.marginPct(profit, revenue), paid, revenue.subtract(paid), rs.getBigDecimal("commissions"));
    }
}
