package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cálculo puro del total facturado de una orden. */
public final class OrderTotals {
    private OrderTotals() {}

    public record Result(BigDecimal net, BigDecimal tax, BigDecimal total) {}

    /** neto = mano de obra + repuestos + cobros adicionales - descuento (mín. 0); total = neto + IVA. */
    public static Result compute(BigDecimal labor, BigDecimal parts, BigDecimal incomeCharges,
                                 BigDecimal discount, BigDecimal taxRate) {
        BigDecimal net = labor.add(parts).add(incomeCharges).subtract(discount).max(BigDecimal.ZERO);
        BigDecimal tax = net.multiply(taxRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new Result(net, tax, net.add(tax));
    }
}
