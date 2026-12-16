package by.bsuir.buysmart.domain.entities;

import by.bsuir.buysmart.domain.common.BaseEntity;
import by.bsuir.buysmart.domain.enums.RequestStatus;
import by.bsuir.buysmart.domain.valueobjects.Money;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class PurchaseRequest extends BaseEntity {
    private final UUID authorId;
    private final UUID departmentId;
    private String itemName;
    private int quantity;
    private Money unitPrice;
    private String justification;
    private RequestStatus status;
    private final List<ApprovalRecord> history = new ArrayList<>();

    public PurchaseRequest(
            UUID authorId,
            UUID departmentId,
            String itemName,
            int quantity,
            Money unitPrice,
            String justification
    ) {
        super();
        this.authorId = Objects.requireNonNull(authorId);
        this.departmentId = Objects.requireNonNull(departmentId);
        this.status = RequestStatus.DRAFT;
        applyFields(itemName, quantity, unitPrice, justification);
    }

    private void applyFields(String itemName, int quantity, Money unitPrice, String justification) {
        if (itemName == null || itemName.isBlank()) {
            throw new IllegalArgumentException("Наименование товара обязательно для заполнения");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным числом больше нуля");
        }
        if (unitPrice == null || !unitPrice.isPositive()) {
            throw new IllegalArgumentException("Цена за единицу должна быть больше нуля");
        }
        if (justification == null || justification.isBlank()) {
            throw new IllegalArgumentException("Обоснование закупки обязательно для заполнения");
        }
        this.itemName = itemName.trim();
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.justification = justification.trim();
        touch();
    }

    public void updateDraft(String itemName, int quantity, Money unitPrice, String justification) {
        if (this.status != RequestStatus.DRAFT) {
            throw new IllegalStateException("Редактирование возможно только в статусе DRAFT");
        }
        applyFields(itemName, quantity, unitPrice, justification);
    }

    public Money getTotalAmount() {
        return unitPrice.multiply(quantity);
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public String getJustification() {
        return justification;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public List<ApprovalRecord> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public void setStatusInternal(RequestStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus);
        touch();
    }

    public void addApprovalRecord(ApprovalRecord record) {
        this.history.add(Objects.requireNonNull(record));
        touch();
    }
}
