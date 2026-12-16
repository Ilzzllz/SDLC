package by.bsuir.buysmart.domain.entities;

import by.bsuir.buysmart.domain.common.BaseEntity;
import by.bsuir.buysmart.domain.valueobjects.Money;

import java.util.Objects;
import java.util.UUID;

public class DepartmentBudget extends BaseEntity {
    private final UUID departmentId;
    private final int fiscalYear;
    private Money annualLimit;
    private Money reservedAmount;
    private Money spentAmount;

    public DepartmentBudget(UUID departmentId, int fiscalYear, Money annualLimit) {
        super();
        this.departmentId = Objects.requireNonNull(departmentId);
        if (fiscalYear < 2020 || fiscalYear > 2100) {
            throw new IllegalArgumentException("Некорректный финансовый год: " + fiscalYear);
        }
        if (annualLimit == null || !annualLimit.isPositive()) {
            throw new IllegalArgumentException("Годовой лимит бюджета должен быть больше нуля");
        }
        this.fiscalYear = fiscalYear;
        this.annualLimit = annualLimit;
        this.reservedAmount = Money.zero();
        this.spentAmount = Money.zero();
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public int getFiscalYear() {
        return fiscalYear;
    }

    public Money getAnnualLimit() {
        return annualLimit;
    }

    public Money getReservedAmount() {
        return reservedAmount;
    }

    public Money getSpentAmount() {
        return spentAmount;
    }

    public Money getAvailableBalance() {
        return annualLimit.subtract(spentAmount).subtract(reservedAmount);
    }

    public boolean canAllocate(Money amount) {
        Objects.requireNonNull(amount);
        return !amount.exceeds(getAvailableBalance());
    }

    public void reserve(Money amount) {
        if (!canAllocate(amount)) {
            throw new IllegalStateException(
                    "Недостаточно средств в бюджете отдела. Остаток: " + getAvailableBalance()
            );
        }
        this.reservedAmount = this.reservedAmount.add(amount);
        touch();
    }

    public void releaseReserve(Money amount) {
        if (amount.exceeds(this.reservedAmount)) {
            throw new IllegalStateException("Нельзя освободить резерв больше зарезервированной суммы");
        }
        this.reservedAmount = this.reservedAmount.subtract(amount);
        touch();
    }

    public void commitReservedExpense(Money amount) {
        if (amount.exceeds(this.reservedAmount)) {
            throw new IllegalStateException("Сумма списания превышает зарезервированный остаток");
        }
        this.reservedAmount = this.reservedAmount.subtract(amount);
        this.spentAmount = this.spentAmount.add(amount);
        touch();
    }

    /**
     * Обновляет годовой лимит. Возвращает true, если новый лимит ниже уже одобренных и зарезервированных сумм (предупреждение REQ-FUNC-005).
     */
    public boolean updateAnnualLimit(Money newLimit) {
        if (newLimit == null || !newLimit.isPositive()) {
            throw new IllegalArgumentException("Новый лимит бюджета должен быть больше нуля");
        }
        this.annualLimit = newLimit;
        touch();
        return spentAmount.add(reservedAmount).exceeds(newLimit);
    }
}
