package cl.jscarrera.taller.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class FinanceDtos {
    private FinanceDtos() {}

    public record MethodResponse(Long id, String code, String name) {
        public static MethodResponse from(PaymentMethod m) {
            return new MethodResponse(m.getId(), m.getCode(), m.getName());
        }
    }

    public record PaymentRequest(
        @NotNull Long methodId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        Instant paidAt,
        @Size(max = 100) String reference) {}

    public record PaymentResponse(Long id, Long orderId, Long methodId, String methodName, BigDecimal amount,
                                  Instant paidAt, String reference) {}

    public record PaymentsView(BigDecimal totalBilled, BigDecimal paid, BigDecimal balance,
                               java.util.List<PaymentResponse> payments) {}

    public record ExpenseRequest(
        @NotNull Expense.Category category,
        @Size(max = 200) String description,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        LocalDate expenseDate,
        Long orderId) {}

    public record ExpenseResponse(Long id, Expense.Category category, String description, BigDecimal amount,
                                  LocalDate expenseDate, Long orderId) {
        public static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(e.getId(), e.getCategory(), e.getDescription(), e.getAmount(),
                e.getExpenseDate(), e.getOrderId());
        }
    }

    /** Rentabilidad de una orden: ingreso = total facturado; costo = repuestos + mano de obra + costos extra. */
    public record OrderProfitability(Long orderId, Long number, String status, BigDecimal netBilled, BigDecimal tax,
                                     BigDecimal revenue, BigDecimal partsCost, BigDecimal laborCost,
                                     BigDecimal extraCost, BigDecimal totalCost, BigDecimal profit,
                                     BigDecimal marginPct, BigDecimal paid, BigDecimal balance,
                                     BigDecimal commissions) {}

    public record Summary(LocalDate from, LocalDate to, long deliveredOrders, BigDecimal revenue,
                          BigDecimal orderCosts, BigDecimal grossProfit, BigDecimal operatingExpenses,
                          BigDecimal netProfit, BigDecimal cashReceived, BigDecimal receivables) {}

    public static BigDecimal marginPct(BigDecimal profit, BigDecimal revenue) {
        if (revenue.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return profit.multiply(BigDecimal.valueOf(100)).divide(revenue, 2, RoundingMode.HALF_UP);
    }
}
