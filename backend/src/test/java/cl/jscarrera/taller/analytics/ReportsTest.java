package cl.jscarrera.taller.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import cl.jscarrera.taller.finance.FinanceDtos.OrderProfitability;
import cl.jscarrera.taller.finance.ProfitabilityService;

class ReportsTest {
    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private static OrderProfitability order(long number, String revenue, String parts, String labor, String extra) {
        BigDecimal cost = bd(parts).add(bd(labor)).add(bd(extra));
        BigDecimal profit = bd(revenue).subtract(cost);
        return new OrderProfitability(number, number, "DELIVERED", bd(revenue), BigDecimal.ZERO, bd(revenue), bd(parts),
            bd(labor), bd(extra), cost, profit, BigDecimal.ZERO, bd(revenue), BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private final ReportService service = new ReportService(mock(JdbcTemplate.class), mock(ProfitabilityService.class));

    @Test
    void profitabilityTotalsMatchRowSums() {
        var orders = List.of(order(1, "119000", "20000", "30000", "5000"), order(2, "59500", "10000", "15000", "0"));
        ReportTable t = service.profitabilityTable(orders, "x");

        assertThat(t.rows()).hasSize(2);
        assertThat((BigDecimal) t.totals().get(1)).isEqualByComparingTo("178500");
        assertThat((BigDecimal) t.totals().get(5)).isEqualByComparingTo("80000");
        // utilidad total = ingreso total - costo total
        assertThat((BigDecimal) t.totals().get(6)).isEqualByComparingTo("98500");
        assertThat(((BigDecimal) t.totals().get(1)).subtract((BigDecimal) t.totals().get(5)))
            .isEqualByComparingTo((BigDecimal) t.totals().get(6));
    }

    @Test
    void xlsxContainsHeaderRowsAndTotals() throws Exception {
        ReportTable t = service.profitabilityTable(List.of(order(7, "1000", "100", "200", "0")), "rango");
        byte[] bytes = new ReportExporter().toXlsx(t);

        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("OT");
            assertThat(sheet.getRow(3).getCell(1).getNumericCellValue()).isEqualTo(1000d);
            assertThat(sheet.getRow(4).getCell(0).getStringCellValue()).isEqualTo("Total");
            assertThat(sheet.getRow(4).getCell(6).getNumericCellValue()).isEqualTo(700d);
        }
    }

    @Test
    void pdfIsGenerated() {
        ReportTable t = service.profitabilityTable(List.of(order(7, "1000", "100", "200", "0")), "rango");
        byte[] pdf = new ReportExporter().toPdf(t);
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void financialReportsRequireFinancePermission() {
        assertThat(ReportType.PROFITABILITY.isFinancial()).isTrue();
        assertThat(ReportType.EXPENSES.isFinancial()).isTrue();
        assertThat(ReportType.INVENTORY.isFinancial()).isFalse();
    }
}
