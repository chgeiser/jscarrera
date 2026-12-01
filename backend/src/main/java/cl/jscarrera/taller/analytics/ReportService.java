package cl.jscarrera.taller.analytics;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.finance.FinanceDtos.OrderProfitability;
import cl.jscarrera.taller.finance.ProfitabilityService;
import lombok.RequiredArgsConstructor;

@Service("analyticsReportService")
@RequiredArgsConstructor
public class ReportService {
    private final JdbcTemplate jdbc;
    private final ProfitabilityService profitability;

    @Transactional(readOnly = true)
    public ReportTable build(ReportType type, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessException("El rango de fechas es inválido");
        }
        String range = from + " a " + to;
        return switch (type) {
            case ORDERS -> orders(from, to, range);
            case PROFITABILITY -> profitabilityTable(profitability.delivered(from, to), range);
            case MECHANICS -> mechanics(from, to, range);
            case INVENTORY -> inventory();
            case EXPENSES -> expenses(from, to, range);
        };
    }

    private ReportTable orders(LocalDate from, LocalDate to, String range) {
        List<List<Object>> rows = jdbc.query("""
            SELECT o.number, o.status, o.entry_at, o.delivered_at,
                   COALESCE(NULLIF(c.business_name, ''), trim(c.first_name || ' ' || c.last_name)) AS customer,
                   v.plate, o.total_billed
            FROM work_orders o JOIN customers c ON c.id = o.customer_id JOIN vehicles v ON v.id = o.vehicle_id
            WHERE o.entry_at >= ? AND o.entry_at < ? ORDER BY o.number
            """, (rs, n) -> row(rs.getLong("number"), rs.getString("status"), rs.getTimestamp("entry_at"),
                rs.getTimestamp("delivered_at"), rs.getString("customer"), rs.getString("plate"),
                rs.getBigDecimal("total_billed")),
            ts(ProfitabilityService.start(from)), ts(ProfitabilityService.end(to)));
        return new ReportTable("Órdenes de servicio", range,
            List.of("OT", "Estado", "Recepción", "Entrega", "Cliente", "Patente", "Total"), rows,
            totals(rows, 6, "Total", 7));
    }

    /** Ingresos y costos salen de los mismos datos que usa el resumen financiero. */
    ReportTable profitabilityTable(List<OrderProfitability> orders, String range) {
        List<List<Object>> rows = new ArrayList<>();
        for (OrderProfitability o : orders) {
            rows.add(row(o.number(), o.revenue(), o.partsCost(), o.laborCost(), o.extraCost(), o.totalCost(),
                o.profit(), o.marginPct()));
        }
        List<Object> totals = totals(rows, 1, "Total", 8);
        for (int c = 1; c <= 6; c++) {
            totals.set(c, sum(rows, c));
        }
        totals.set(7, null);
        return new ReportTable("Rentabilidad por orden (entregadas)", range,
            List.of("OT", "Ingreso", "Repuestos", "Mano de obra", "Extras", "Costo total", "Utilidad", "Margen %"),
            rows, totals);
    }

    private ReportTable mechanics(LocalDate from, LocalDate to, String range) {
        var s = ts(ProfitabilityService.start(from));
        var e = ts(ProfitabilityService.end(to));
        List<List<Object>> rows = jdbc.query("""
            SELECT m.full_name, COUNT(DISTINCT wm.order_id) AS orders, COALESCE(SUM(wm.hours_worked), 0) AS hours,
              (SELECT COALESCE(SUM(i.labor_price), 0) FROM work_order_items i JOIN work_orders o2 ON o2.id = i.order_id
                WHERE i.mechanic_id = m.id AND o2.status = 'DELIVERED'
                  AND o2.delivered_at >= ? AND o2.delivered_at < ?) AS labor,
              COALESCE(SUM(wm.commission_amount), 0) AS commission
            FROM mechanics m JOIN work_order_mechanics wm ON wm.mechanic_id = m.id
              JOIN work_orders o ON o.id = wm.order_id
            WHERE o.status = 'DELIVERED' AND o.delivered_at >= ? AND o.delivered_at < ?
            GROUP BY m.id, m.full_name ORDER BY commission DESC
            """, (rs, n) -> row(rs.getString("full_name"), rs.getLong("orders"), rs.getBigDecimal("hours"),
                rs.getBigDecimal("labor"), rs.getBigDecimal("commission")), s, e, s, e);
        List<Object> totals = totals(rows, 1, "Total", 5);
        for (int c = 1; c <= 4; c++) {
            totals.set(c, sum(rows, c));
        }
        return new ReportTable("Productividad de mecánicos (órdenes entregadas)", range,
            List.of("Mecánico", "Órdenes", "Horas", "Mano de obra", "Comisión"), rows, totals);
    }

    private ReportTable inventory() {
        List<List<Object>> rows = jdbc.query("""
            SELECT sku, name, stock, min_stock, unit_cost, stock * unit_cost AS valuation,
                   CASE WHEN stock <= min_stock THEN 'BAJO' ELSE 'OK' END AS state
            FROM spare_parts WHERE active = true ORDER BY name
            """, (rs, n) -> row(rs.getString("sku"), rs.getString("name"), rs.getBigDecimal("stock"),
                rs.getBigDecimal("min_stock"), rs.getBigDecimal("unit_cost"), rs.getBigDecimal("valuation"),
                rs.getString("state")));
        return new ReportTable("Inventario valorizado", "Stock actual", List.of("SKU", "Repuesto", "Stock",
            "Mínimo", "Costo unit.", "Valor", "Estado"), rows, totals(rows, 5, "Valor total", 7));
    }

    private ReportTable expenses(LocalDate from, LocalDate to, String range) {
        List<List<Object>> rows = jdbc.query("""
            SELECT expense_date, category, description, amount FROM expenses
            WHERE expense_date BETWEEN ? AND ? ORDER BY expense_date, id
            """, (rs, n) -> row(rs.getDate("expense_date").toString(), rs.getString("category"),
                rs.getString("description"), rs.getBigDecimal("amount")),
            java.sql.Date.valueOf(from), java.sql.Date.valueOf(to));
        return new ReportTable("Gastos", range, List.of("Fecha", "Categoría", "Descripción", "Monto"), rows,
            totals(rows, 3, "Total", 4));
    }

    private static java.sql.Timestamp ts(java.time.Instant i) {
        return java.sql.Timestamp.from(i);
    }

    private static List<Object> row(Object... values) {
        return new ArrayList<>(java.util.Arrays.asList(values));
    }

    /** Fila de totales con etiqueta en la primera columna y la suma de la columna {@code sumCol}. */
    private static List<Object> totals(List<List<Object>> rows, int sumCol, String label, int width) {
        List<Object> t = new ArrayList<>(java.util.Collections.nCopies(width, null));
        t.set(0, label);
        t.set(sumCol, sum(rows, sumCol));
        return t;
    }

    static BigDecimal sum(List<List<Object>> rows, int col) {
        BigDecimal total = BigDecimal.ZERO;
        for (List<Object> r : rows) {
            if (r.get(col) instanceof BigDecimal b) {
                total = total.add(b);
            } else if (r.get(col) instanceof Number n) {
                total = total.add(BigDecimal.valueOf(n.doubleValue()));
            }
        }
        return total;
    }
}
