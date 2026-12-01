package cl.jscarrera.taller.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.workorder.OrderTotals;
import cl.jscarrera.taller.workorder.WorkOrderStatus;

class FinanceConsistencyTest {
    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void totalIncludesIncomeChargesDiscountAndVat() {
        var r = OrderTotals.compute(bd("100000"), bd("50000"), bd("10000"), bd("20000"), bd("19"));
        assertThat(r.net()).isEqualByComparingTo("140000");
        assertThat(r.tax()).isEqualByComparingTo("26600");
        assertThat(r.total()).isEqualByComparingTo("166600");
        assertThat(r.net().add(r.tax())).isEqualByComparingTo(r.total());
    }

    @Test
    void discountNeverMakesNetNegative() {
        var r = OrderTotals.compute(bd("1000"), bd("0"), bd("0"), bd("5000"), bd("19"));
        assertThat(r.total()).isEqualByComparingTo("0");
    }

    @Test
    void paymentCannotExceedBalance() {
        assertThat(PaymentService.checkPayable(WorkOrderStatus.FINISHED, bd("1000"), bd("400"), bd("600")))
            .isEqualByComparingTo("0");
        assertThatThrownBy(() -> PaymentService.checkPayable(WorkOrderStatus.FINISHED, bd("1000"), bd("400"), bd("600.01")))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    void cancelledOrderRejectsPayments() {
        assertThatThrownBy(() -> PaymentService.checkPayable(WorkOrderStatus.CANCELLED, bd("1000"), bd("0"), bd("1")))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    void marginIsProfitOverRevenueAndSafeWithZeroRevenue() {
        assertThat(FinanceDtos.marginPct(bd("25"), bd("100"))).isEqualByComparingTo("25.00");
        assertThat(FinanceDtos.marginPct(bd("-10"), bd("0"))).isEqualByComparingTo("0");
    }
}
