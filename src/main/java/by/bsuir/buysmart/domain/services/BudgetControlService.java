package by.bsuir.buysmart.domain.services;

import by.bsuir.buysmart.domain.entities.DepartmentBudget;
import by.bsuir.buysmart.domain.entities.PurchaseRequest;
import by.bsuir.buysmart.domain.valueobjects.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Изолированный переиспользуемый сервис контроля бюджетов отделов (REQ-REUSE-001, REQ-FUNC-003).
 */
public class BudgetControlService implements IBudgetControlService {

    @Override
    public void ensureWithinLimit(DepartmentBudget budget, PurchaseRequest request) {
        validateSameDepartment(budget, request);
        Money total = request.getTotalAmount();
        if (!budget.canAllocate(total)) {
            throw new IllegalStateException(
                    "Недостаточно средств в бюджете отдела. Остаток: " + budget.getAvailableBalance()
            );
        }
    }

    @Override
    public void reserveForRequest(DepartmentBudget budget, PurchaseRequest request) {
        ensureWithinLimit(budget, request);
        budget.reserve(request.getTotalAmount());
    }

    @Override
    public void releaseForRequest(DepartmentBudget budget, PurchaseRequest request) {
        validateSameDepartment(budget, request);
        budget.releaseReserve(request.getTotalAmount());
    }

    @Override
    public void commitForRequest(DepartmentBudget budget, PurchaseRequest request) {
        validateSameDepartment(budget, request);
        budget.commitReservedExpense(request.getTotalAmount());
    }

    @Override
    public BigDecimal calculateUtilizationPercent(DepartmentBudget budget) {
        Objects.requireNonNull(budget);
        BigDecimal used = budget.getSpentAmount().add(budget.getReservedAmount()).getAmount();
        BigDecimal limit = budget.getAnnualLimit().getAmount();
        return used.multiply(BigDecimal.valueOf(100)).divide(limit, 2, RoundingMode.HALF_UP);
    }

    private void validateSameDepartment(DepartmentBudget budget, PurchaseRequest request) {
        Objects.requireNonNull(budget, "Бюджет отдела обязателен");
        Objects.requireNonNull(request, "Заявка обязательна");
        if (!budget.getDepartmentId().equals(request.getDepartmentId())) {
            throw new IllegalArgumentException("Заявка и бюджет принадлежат разным отделам");
        }
    }
}
