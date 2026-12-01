package cl.jscarrera.taller.analytics;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.finance.FinanceDtos;
import cl.jscarrera.taller.finance.ProfitabilityService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {
    public record MonthPoint(String month, BigDecimal revenue, BigDecimal cash) {}

    public record TopService(String name, long count) {}

    /** {@code finance} y {@code monthly} son null si el usuario no tiene FINANCE_READ. */
    public record Dashboard(LocalDate from, LocalDate to, long openOrders, Map<String, Long> ordersByStatus,
                            long ordersReceived, long ordersDelivered, long lowStockParts,
                            List<TopService> topServices, FinanceDtos.Summary finance, List<MonthPoint> monthly) {}

    private final JdbcTemplate jdbc;
    private final ProfitabilityService profitability;

    @Transactional(readOnly = true)
    public Dashboard build(LocalDate from, LocalDate to, boolean includeFinance) {
        var s = java.sql.Timestamp.from(ProfitabilityService.start(from));
        var e = java.sql.Timestamp.from(ProfitabilityService.end(to));

        Map<String, Long> byStatus = new LinkedHashMap<>();
        jdbc.query("SELECT status, COUNT(*) AS n FROM work_orders GROUP BY status ORDER BY status",
            rs -> { byStatus.put(rs.getString("status"), rs.getLong("n")); });
        long open = byStatus.entrySet().stream()
            .filter(x -> !x.getKey().equals("DELIVERED") && !x.getKey().equals("CANCELLED"))
            .mapToLong(Map.Entry::getValue).sum();

        long received = count("SELECT COUNT(*) FROM work_orders WHERE entry_at >= ? AND entry_at < ?", s, e);
        long delivered = count("SELECT COUNT(*) FROM work_orders WHERE status = 'DELIVERED' "
            + "AND delivered_at >= ? AND delivered_at < ?", s, e);
        long lowStock = count("SELECT COUNT(*) FROM spare_parts WHERE active = true AND stock <= min_stock");
        List<TopService> top = jdbc.query("""
            SELECT sv.name, COUNT(*) AS n FROM work_order_items i
              JOIN services sv ON sv.id = i.service_id JOIN work_orders o ON o.id = i.order_id
            WHERE o.status = 'DELIVERED' AND o.delivered_at >= ? AND o.delivered_at < ?
            GROUP BY sv.id, sv.name ORDER BY n DESC, sv.name LIMIT 5
            """, (rs, n) -> new TopService(rs.getString("name"), rs.getLong("n")), s, e);

        FinanceDtos.Summary finance = null;
        List<MonthPoint> monthly = null;
        if (includeFinance) {
            finance = profitability.summary(from, to);
            monthly = monthly(YearMonth.from(to));
        }
        return new Dashboard(from, to, open, byStatus, received, delivered, lowStock, top, finance, monthly);
    }

    private List<MonthPoint> monthly(YearMonth last) {
        List<MonthPoint> points = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth m = last.minusMonths(i);
            var s = java.sql.Timestamp.from(ProfitabilityService.start(m.atDay(1)));
            var e = java.sql.Timestamp.from(ProfitabilityService.end(m.atEndOfMonth()));
            BigDecimal revenue = decimal("SELECT COALESCE(SUM(total_billed), 0) FROM work_orders "
                + "WHERE status = 'DELIVERED' AND delivered_at >= ? AND delivered_at < ?", s, e);
            BigDecimal cash = decimal("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE paid_at >= ? AND paid_at < ?", s, e);
            points.add(new MonthPoint(m.toString(), revenue, cash));
        }
        return points;
    }

    private long count(String sql, Object... args) {
        Long v = jdbc.queryForObject(sql, Long.class, args);
        return v == null ? 0 : v;
    }

    private BigDecimal decimal(String sql, Object... args) {
        BigDecimal v = jdbc.queryForObject(sql, BigDecimal.class, args);
        return v == null ? BigDecimal.ZERO : v;
    }
}
