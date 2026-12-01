package cl.jscarrera.taller.finance;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.workorder.WorkOrderService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExpenseService {
    private final ExpenseRepository repository;
    private final WorkOrderService orderService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public List<FinanceDtos.ExpenseResponse> list(Expense.Category category, LocalDate from, LocalDate to) {
        return repository.search(category, from, to).stream().map(FinanceDtos.ExpenseResponse::from).toList();
    }

    @Transactional
    public FinanceDtos.ExpenseResponse create(FinanceDtos.ExpenseRequest req) {
        Expense e = Expense.builder().createdBy(currentUser.id()).build();
        apply(e, req);
        return FinanceDtos.ExpenseResponse.from(repository.save(e));
    }

    @Transactional
    public FinanceDtos.ExpenseResponse update(Long id, FinanceDtos.ExpenseRequest req) {
        Expense e = repository.findById(id).orElseThrow(() -> new NotFoundException("Gasto no encontrado"));
        apply(e, req);
        return FinanceDtos.ExpenseResponse.from(e);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(repository.findById(id).orElseThrow(() -> new NotFoundException("Gasto no encontrado")));
    }

    private void apply(Expense e, FinanceDtos.ExpenseRequest req) {
        if (req.orderId() != null) {
            orderService.find(req.orderId());
        }
        e.setCategory(req.category());
        e.setDescription(req.description());
        e.setAmount(req.amount());
        e.setExpenseDate(req.expenseDate() == null ? LocalDate.now() : req.expenseDate());
        e.setOrderId(req.orderId());
    }
}
