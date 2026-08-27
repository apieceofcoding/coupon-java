package com.apiece.coupon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "issuance_dlt_log",
        indexes = {
                @Index(name = "idx_issuance_dlt_message_key", columnList = "message_key")
        }
)
public class IssuanceDltLog {

    @Column(name = "message_key", nullable = false, length = 300)
    private String messageKey;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private IssuanceDltStatus status;

    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    protected IssuanceDltLog() {
    }

    public IssuanceDltLog(
            String messageKey,
            String payload,
            String errorMessage,
            LocalDateTime receivedAt
    ) {
        this(messageKey, payload, errorMessage, IssuanceDltStatus.PENDING, receivedAt, null);
    }

    public IssuanceDltLog(
            String messageKey,
            String payload,
            String errorMessage,
            IssuanceDltStatus status,
            LocalDateTime receivedAt,
            Long id
    ) {
        this.messageKey = messageKey;
        this.payload = payload;
        this.errorMessage = errorMessage;
        this.status = status;
        this.receivedAt = receivedAt;
        this.id = id;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public void setMessageKey(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public IssuanceDltStatus getStatus() {
        return status;
    }

    public void setStatus(IssuanceDltStatus status) {
        this.status = status;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
