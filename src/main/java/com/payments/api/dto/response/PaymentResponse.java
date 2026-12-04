package com.payments.api.dto.response;

import com.payments.api.model.PaymentMethod;
import com.payments.api.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentResponse(
    UUID id,
    String externalId,
    BigDecimal amount,
    String currency,
    PaymentMethod method,
    PaymentStatus status,
    String pixCode,
    String failureReason,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
