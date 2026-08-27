package com.apiece.coupon.api.dto;

import com.apiece.coupon.domain.IssuanceDltLog;
import java.time.LocalDateTime;
import java.util.Objects;

public class IssuanceDltResponse {

    private final long id;
    private final String messageKey;
    private final String payload;
    private final String errorMessage;
    private final String status;
    private final LocalDateTime receivedAt;

    public IssuanceDltResponse(
            long id,
            String messageKey,
            String payload,
            String errorMessage,
            String status,
            LocalDateTime receivedAt
    ) {
        this.id = id;
        this.messageKey = messageKey;
        this.payload = payload;
        this.errorMessage = errorMessage;
        this.status = status;
        this.receivedAt = receivedAt;
    }

    public static IssuanceDltResponse from(IssuanceDltLog log) {
        return new IssuanceDltResponse(
                Objects.requireNonNull(log.getId()),
                log.getMessageKey(),
                log.getPayload(),
                log.getErrorMessage(),
                log.getStatus().name(),
                log.getReceivedAt()
        );
    }

    public long getId() {
        return id;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getPayload() {
        return payload;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }
}
