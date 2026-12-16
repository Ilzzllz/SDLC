package by.bsuir.buysmart.domain.services;

import by.bsuir.buysmart.domain.entities.DepartmentBudget;
import by.bsuir.buysmart.domain.entities.PurchaseRequest;

import java.math.BigDecimal;

public interface IBudgetControlService {
    void ensureWithinLimit(DepartmentBudget budget, PurchaseRequest request);

    void reserveForRequest(DepartmentBudget budget, PurchaseRequest request);

    void releaseForRequest(DepartmentBudget budget, PurchaseRequest request);

    void commitForRequest(DepartmentBudget budget, PurchaseRequest request);

    BigDecimal calculateUtilizationPercent(DepartmentBudget budget);
}
