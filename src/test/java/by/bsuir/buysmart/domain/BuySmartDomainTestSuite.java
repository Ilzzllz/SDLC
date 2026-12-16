package by.bsuir.buysmart.domain;

import by.bsuir.buysmart.domain.entities.DepartmentBudget;
import by.bsuir.buysmart.domain.entities.PurchaseRequest;
import by.bsuir.buysmart.domain.enums.RequestStatus;
import by.bsuir.buysmart.domain.enums.UserRole;
import by.bsuir.buysmart.domain.services.ApprovalStateMachine;
import by.bsuir.buysmart.domain.services.BudgetControlService;
import by.bsuir.buysmart.domain.valueobjects.Money;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Автономный набор модульных тестов доменного ядра «BuySmart» (Java 21).
 */
public class BuySmartDomainTestSuite {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        run("1. shouldCalculateRequestTotalWithExactBigDecimalPrecision",
                BuySmartDomainTestSuite::shouldCalculateRequestTotalWithExactBigDecimalPrecision);
        run("2. shouldBlockSubmissionWhenAmountExceedsAvailableBudget",
                BuySmartDomainTestSuite::shouldBlockSubmissionWhenAmountExceedsAvailableBudget);
        run("3. shouldCompleteFullTwoStageApprovalAndCommitBudget",
                BuySmartDomainTestSuite::shouldCompleteFullTwoStageApprovalAndCommitBudget);
        run("4. shouldForbidFinancierApprovalSkippingDepartmentManager",
                BuySmartDomainTestSuite::shouldForbidFinancierApprovalSkippingDepartmentManager);
        run("5. shouldReleaseReservedBudgetAndRequireCommentOnRejection",
                BuySmartDomainTestSuite::shouldReleaseReservedBudgetAndRequireCommentOnRejection);
        run("6. shouldAllowWithdrawFromManagerReviewBackToDraftAndForbidInFinancierReview",
                BuySmartDomainTestSuite::shouldAllowWithdrawFromManagerReviewBackToDraftAndForbidInFinancierReview);

        System.out.println("==========================================");
        System.out.printf("BuySmart Domain Tests Summary: %d/%d PASSED%n", passed, passed + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + t.getMessage());
            t.printStackTrace(System.out);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " | expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    private static void shouldCalculateRequestTotalWithExactBigDecimalPrecision() {
        PurchaseRequest req = new PurchaseRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Ноутбук рабочий",
                3,
                Money.ofByn("1499.95"),
                "Оснащение рабочих мест разработчиков"
        );
        assertEquals(Money.ofByn("4499.85"), req.getTotalAmount(), "Точная сумма заявки в BigDecimal");
        assertEquals(RequestStatus.DRAFT, req.getStatus(), "Начальный статус должен быть DRAFT");
    }

    private static void shouldBlockSubmissionWhenAmountExceedsAvailableBudget() {
        UUID deptId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        DepartmentBudget budget = new DepartmentBudget(deptId, 2026, Money.ofByn("2000.00"));
        PurchaseRequest req = new PurchaseRequest(
                empId, deptId, "Сервер стойка", 1, Money.ofByn("2500.00"), "Обновление стенда"
        );
        ApprovalStateMachine sm = new ApprovalStateMachine(new BudgetControlService());

        boolean thrown = false;
        try {
            sm.submit(req, budget, empId);
        } catch (IllegalStateException ex) {
            thrown = ex.getMessage().contains("Недостаточно средств в бюджете отдела");
        }
        assertTrue(thrown, "Превышение лимита бюджета должно блокироваться (REQ-FUNC-003)");
        assertEquals(RequestStatus.DRAFT, req.getStatus(), "Статус должен остаться DRAFT");
        assertEquals(Money.ofByn("2000.00"), budget.getAvailableBalance(), "Остаток не должен измениться");
    }

    private static void shouldCompleteFullTwoStageApprovalAndCommitBudget() {
        UUID deptId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        UUID mgrId = UUID.randomUUID();
        UUID finId = UUID.randomUUID();

        DepartmentBudget budget = new DepartmentBudget(deptId, 2026, Money.ofByn("10000.00"));
        PurchaseRequest req = new PurchaseRequest(
                empId, deptId, "Ноутбук", 2, Money.ofByn("1500.00"), "Новые сотрудники"
        );
        BudgetControlService budgetSvc = new BudgetControlService();
        ApprovalStateMachine sm = new ApprovalStateMachine(budgetSvc);

        sm.submit(req, budget, empId);
        assertEquals(RequestStatus.PENDING_MANAGER, req.getStatus(), "После submit -> PENDING_MANAGER");
        assertEquals(Money.ofByn("3000.00"), budget.getReservedAmount(), "Сумма должна зарезервироваться");
        assertEquals(Money.ofByn("7000.00"), budget.getAvailableBalance(), "Доступный остаток уменьшен на резерв");

        sm.approveByManager(req, mgrId);
        assertEquals(RequestStatus.PENDING_FINANCIER, req.getStatus(), "После руководителя -> PENDING_FINANCIER");

        sm.approveByFinancier(req, budget, finId);
        assertEquals(RequestStatus.APPROVED, req.getStatus(), "После финансиста -> APPROVED");
        assertEquals(Money.zero(), budget.getReservedAmount(), "Резерв обнулён");
        assertEquals(Money.ofByn("3000.00"), budget.getSpentAmount(), "Сумма перешла в spentAmount");
        assertEquals(new BigDecimal("30.00"), budgetSvc.calculateUtilizationPercent(budget), "Освоение 30.00%");
        assertEquals(3, req.getHistory().size(), "В ленте аудита 3 записи переходов");
    }

    private static void shouldForbidFinancierApprovalSkippingDepartmentManager() {
        UUID deptId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        UUID finId = UUID.randomUUID();

        DepartmentBudget budget = new DepartmentBudget(deptId, 2026, Money.ofByn("5000.00"));
        PurchaseRequest req = new PurchaseRequest(
                empId, deptId, "Бумага А4", 10, Money.ofByn("15.00"), "Канцелярия"
        );
        ApprovalStateMachine sm = new ApprovalStateMachine(new BudgetControlService());
        sm.submit(req, budget, empId);

        boolean blocked = false;
        try {
            sm.approveByFinancier(req, budget, finId);
        } catch (IllegalStateException ex) {
            blocked = true;
        }
        assertTrue(blocked, "Финансист не должен одобрять заявку в обход руководителя (REQ-FUNC-004)");
    }

    private static void shouldReleaseReservedBudgetAndRequireCommentOnRejection() {
        UUID deptId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        UUID mgrId = UUID.randomUUID();

        DepartmentBudget budget = new DepartmentBudget(deptId, 2026, Money.ofByn("5000.00"));
        PurchaseRequest req = new PurchaseRequest(
                empId, deptId, "Монитор 4K", 1, Money.ofByn("1200.00"), "Замена дисплея"
        );
        ApprovalStateMachine sm = new ApprovalStateMachine(new BudgetControlService());
        sm.submit(req, budget, empId);

        boolean emptyCommentRejected = false;
        try {
            sm.reject(req, budget, mgrId, UserRole.DEPARTMENT_MANAGER, "   ");
        } catch (IllegalArgumentException ex) {
            emptyCommentRejected = true;
        }
        assertTrue(emptyCommentRejected, "Отклонение без комментария должно запрещаться");

        sm.reject(req, budget, mgrId, UserRole.DEPARTMENT_MANAGER, "Отложить на следующий квартал");
        assertEquals(RequestStatus.REJECTED, req.getStatus(), "Статус REJECTED");
        assertEquals(Money.zero(), budget.getReservedAmount(), "Резерв освобождён после отказа");
        assertEquals(Money.ofByn("5000.00"), budget.getAvailableBalance(), "Доступный остаток восстановлен");
    }

    private static void shouldAllowWithdrawFromManagerReviewBackToDraftAndForbidInFinancierReview() {
        UUID deptId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        UUID mgrId = UUID.randomUUID();

        DepartmentBudget budget = new DepartmentBudget(deptId, 2026, Money.ofByn("5000.00"));
        PurchaseRequest req = new PurchaseRequest(
                empId, deptId, "Клавиатура", 2, Money.ofByn("150.00"), "Замена периферии"
        );
        ApprovalStateMachine sm = new ApprovalStateMachine(new BudgetControlService());

        sm.submit(req, budget, empId);
        sm.withdraw(req, budget, empId);
        assertEquals(RequestStatus.DRAFT, req.getStatus(), "После отзыва статус снова DRAFT");
        assertEquals(Money.zero(), budget.getReservedAmount(), "Резерв снят при отзыве");

        req.updateDraft("Клавиатура механическая", 2, Money.ofByn("180.00"), "Уточнение модели");
        sm.submit(req, budget, empId);
        sm.approveByManager(req, mgrId);

        boolean withdrawBlocked = false;
        try {
            sm.withdraw(req, budget, empId);
        } catch (IllegalStateException ex) {
            withdrawBlocked = true;
        }
        assertTrue(withdrawBlocked, "На стадии PENDING_FINANCIER отзыв автором запрещён (REQ-FUNC-006)");
    }
}
