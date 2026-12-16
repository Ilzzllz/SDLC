package by.bsuir.buysmart.domain.services;

import by.bsuir.buysmart.domain.entities.ApprovalRecord;
import by.bsuir.buysmart.domain.entities.DepartmentBudget;
import by.bsuir.buysmart.domain.entities.PurchaseRequest;
import by.bsuir.buysmart.domain.enums.RequestStatus;
import by.bsuir.buysmart.domain.enums.UserRole;

import java.util.Objects;
import java.util.UUID;

/**
 * Конечный автомат последовательного маршрута согласования заявок (REQ-FUNC-004, REQ-FUNC-006).
 */
public class ApprovalStateMachine implements IApprovalStateMachine {
    private final IBudgetControlService budgetControl;

    public ApprovalStateMachine(IBudgetControlService budgetControl) {
        this.budgetControl = Objects.requireNonNull(budgetControl);
    }

    @Override
    public ApprovalRecord submit(PurchaseRequest request, DepartmentBudget budget, UUID actorId) {
        if (request.getStatus() != RequestStatus.DRAFT) {
            throw new IllegalStateException("Отправить на согласование можно только черновик (DRAFT)");
        }
        if (!request.getAuthorId().equals(actorId)) {
            throw new SecurityException("Отправлять заявку может только её автор");
        }
        budgetControl.reserveForRequest(budget, request);
        return applyTransition(
                request,
                actorId,
                UserRole.EMPLOYEE,
                RequestStatus.PENDING_MANAGER,
                "Отправлено на согласование руководителю"
        );
    }

    @Override
    public ApprovalRecord withdraw(PurchaseRequest request, DepartmentBudget budget, UUID actorId) {
        if (request.getStatus() != RequestStatus.PENDING_MANAGER) {
            throw new IllegalStateException(
                    "Отзыв заявки возможен только в статусе PENDING_MANAGER (REQ-FUNC-006)"
            );
        }
        if (!request.getAuthorId().equals(actorId)) {
            throw new SecurityException("Отозвать заявку может только её автор");
        }
        budgetControl.releaseForRequest(budget, request);
        return applyTransition(
                request,
                actorId,
                UserRole.EMPLOYEE,
                RequestStatus.DRAFT,
                "Заявка отозвана автором в черновик"
        );
    }

    @Override
    public ApprovalRecord approveByManager(PurchaseRequest request, UUID managerId) {
        if (request.getStatus() != RequestStatus.PENDING_MANAGER) {
            throw new IllegalStateException("Руководитель может одобрять только заявки в статусе PENDING_MANAGER");
        }
        if (request.getAuthorId().equals(managerId)) {
            throw new SecurityException("Автор не может единолично согласовать собственную заявку (BG-2)");
        }
        return applyTransition(
                request,
                managerId,
                UserRole.DEPARTMENT_MANAGER,
                RequestStatus.PENDING_FINANCIER,
                "Одобрено руководителем отдела"
        );
    }

    @Override
    public ApprovalRecord approveByFinancier(PurchaseRequest request, DepartmentBudget budget, UUID financierId) {
        if (request.getStatus() != RequestStatus.PENDING_FINANCIER) {
            throw new IllegalStateException(
                    "Финансист не может одобрить заявку в обход руководителя (требуется PENDING_FINANCIER)"
            );
        }
        budgetControl.commitForRequest(budget, request);
        return applyTransition(
                request,
                financierId,
                UserRole.FINANCIER,
                RequestStatus.APPROVED,
                "Финальное одобрение финансистом; средства списаны"
        );
    }

    @Override
    public ApprovalRecord reject(
            PurchaseRequest request,
            DepartmentBudget budget,
            UUID actorId,
            UserRole role,
            String comment
    ) {
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("При отклонении заявки обязателен комментарий с причиной отказа");
        }
        RequestStatus current = request.getStatus();
        boolean validManagerReject = current == RequestStatus.PENDING_MANAGER && role == UserRole.DEPARTMENT_MANAGER;
        boolean validFinancierReject = current == RequestStatus.PENDING_FINANCIER && role == UserRole.FINANCIER;
        if (!validManagerReject && !validFinancierReject) {
            throw new IllegalStateException("Недопустимое отклонение для статуса " + current + " и роли " + role);
        }
        budgetControl.releaseForRequest(budget, request);
        return applyTransition(request, actorId, role, RequestStatus.REJECTED, comment);
    }

    private ApprovalRecord applyTransition(
            PurchaseRequest request,
            UUID actorId,
            UserRole role,
            RequestStatus nextStatus,
            String comment
    ) {
        RequestStatus previous = request.getStatus();
        request.setStatusInternal(nextStatus);
        ApprovalRecord record = new ApprovalRecord(
                request.getId(),
                actorId,
                role,
                previous,
                nextStatus,
                comment
        );
        request.addApprovalRecord(record);
        return record;
    }
}
