package cl.jscarrera.taller.finance;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    @Query("""
        SELECT e FROM Expense e
        WHERE (:category IS NULL OR e.category = :category)
          AND e.expenseDate >= :from AND e.expenseDate <= :to
        ORDER BY e.expenseDate DESC, e.id DESC
        """)
    List<Expense> search(@Param("category") Expense.Category category,
                         @Param("from") LocalDate from, @Param("to") LocalDate to);
}
