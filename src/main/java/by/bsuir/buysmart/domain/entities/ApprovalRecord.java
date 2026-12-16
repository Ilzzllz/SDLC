package by.bsuir.buysmart.domain.entities;

import by.bsuir.buysmart.domain.common.BaseEntity;
import by.bsuir.buysmart.domain.enums.RequestStatus;
import by.bsuir.buysmart.domain.enums.UserRole;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class ApprovalRecord extends BaseEntity {
    private final UUID requestId;
    private final UUID approverId;
    private final UserRole approverRole;
    private final RequestStatus fromStatus;
    private final RequestStatus toStatus;
    private final String comment;
    private final LocalDateTime actedAt;

    public ApprovalRecord(
            UUID requestId,
            UUID approverId,
            UserRole approverRole,
            RequestStatus fromStatus,
            RequestStatus toStatus,
            String comment
    ) {
        super();
        this.requestId = Objects.requireNonNull(requestId);
        this.approverId = Objects.requireNonNull(approverId);
        this.approverRole = Objects.requireNonNull(approverRole);
        this.fromStatus = Objects.requireNonNull(fromStatus);
        this.toStatus = Objects.requireNonNull(toStatus);
        this.comment = comment == null ? "" : comment.trim();
        this.actedAt = LocalDateTime.now();
    }

    public UUID getRequestId() {
        return requestId;
    }

    public UUID getApproverId() {
        return approverId;
    }

    public UserRole getApproverRole() {
        return approverRole;
    }

    public RequestStatus getFromStatus() {
        return fromStatus;
    }

    public RequestStatus getToStatus() {
        return toStatus;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getActedAt() {
        return actedAt;
    }
}
