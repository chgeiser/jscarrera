package cl.jscarrera.taller.analytics;

public enum ReportType {
    ORDERS(false), PROFITABILITY(true), MECHANICS(false), INVENTORY(false), EXPENSES(true);

    private final boolean financial;

    ReportType(boolean financial) {
        this.financial = financial;
    }

    /** Los reportes financieros además exigen FINANCE_READ. */
    public boolean isFinancial() {
        return financial;
    }
}
