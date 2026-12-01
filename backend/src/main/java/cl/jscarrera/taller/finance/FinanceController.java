package cl.jscarrera.taller.finance;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FinanceController {
    private final PaymentService payments;
    private final ExpenseService expenses;
    private final ProfitabilityService profitability;

    @GetMapping("/payment-methods")
    @PreAuthorize("isAuthenticated()")
    public List<FinanceDtos.MethodResponse> methods() {
        return payments.methods();
    }

    @GetMapping("/work-orders/{orderId}/payments")
    @PreAuthorize("hasAnyAuthority('PAYMENT_CREATE','FINANCE_READ')")
    public FinanceDtos.PaymentsView listPayments(@PathVariable Long orderId) {
        return payments.list(orderId);
    }

    @PostMapping("/work-orders/{orderId}/payments")
    @PreAuthorize("hasAuthority('PAYMENT_CREATE')")
    public FinanceDtos.PaymentsView pay(@PathVariable Long orderId, @Valid @RequestBody FinanceDtos.PaymentRequest req) {
        return payments.register(orderId, req);
    }

    @DeleteMapping("/work-orders/{orderId}/payments/{paymentId}")
    @PreAuthorize("hasAuthority('FINANCE_READ')")
    public FinanceDtos.PaymentsView deletePayment(@PathVariable Long orderId, @PathVariable Long paymentId) {
        return payments.delete(orderId, paymentId);
    }

    @GetMapping("/expenses")
    @PreAuthorize("hasAnyAuthority('EXPENSE_MANAGE','FINANCE_READ')")
    public List<FinanceDtos.ExpenseResponse> listExpenses(
            @RequestParam(required = false) Expense.Category category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        return expenses.list(category, from == null ? end.withDayOfMonth(1) : from, end);
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAuthority('EXPENSE_MANAGE')")
    public FinanceDtos.ExpenseResponse createExpense(@Valid @RequestBody FinanceDtos.ExpenseRequest req) {
        return expenses.create(req);
    }

    @PutMapping("/expenses/{id}")
    @PreAuthorize("hasAuthority('EXPENSE_MANAGE')")
    public FinanceDtos.ExpenseResponse updateExpense(@PathVariable Long id, @Valid @RequestBody FinanceDtos.ExpenseRequest req) {
        return expenses.update(id, req);
    }

    @DeleteMapping("/expenses/{id}")
    @PreAuthorize("hasAuthority('EXPENSE_MANAGE')")
    public void deleteExpense(@PathVariable Long id) {
        expenses.delete(id);
    }

    @GetMapping("/finance/orders/{orderId}")
    @PreAuthorize("hasAuthority('FINANCE_READ')")
    public FinanceDtos.OrderProfitability orderProfitability(@PathVariable Long orderId) {
        return profitability.forOrder(orderId);
    }

    @GetMapping("/finance/summary")
    @PreAuthorize("hasAuthority('FINANCE_READ')")
    public FinanceDtos.Summary summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        return profitability.summary(from == null ? end.withDayOfMonth(1) : from, end);
    }
}
