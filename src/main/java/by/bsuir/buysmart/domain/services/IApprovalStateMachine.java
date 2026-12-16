package by.bsuir.buysmart.domain.services;

import by.bsuir.buysmart.domain.entities.ApprovalRecord;
import by.bsuir.buysmart.domain.entities.DepartmentBudget;
import by.bsuir.buysmart.domain.entities.PurchaseRequest;
import by.bsuir.buysmart.domain.enums.UserRole;

import java.util.UUID;

public interface IApprovalStateMachine {
    ApprovalRecord submit(PurchaseRequest request, DepartmentBudget budget, UUID actorId);

    ApprovalRecord withdraw(PurchaseRequest request, DepartmentBudget budget, UUID actorId);

    ApprovalRecord approveByManager(PurchaseRequest request, UUID managerId);

    ApprovalRecord approveByFinancier(PurchaseRequest request, DepartmentBudget budget, UUID financierId);

    ApprovalRecord reject(
            PurchaseRequest request,
            DepartmentBudget budget,
            UUID actorId,
            UserRole role,
            String comment
    );
}
