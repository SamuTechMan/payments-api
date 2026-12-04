package com.payments.api.dto.request;

import com.payments.api.model.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentRequest(
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    @Schema(example = "149.90")
    BigDecimal amount,

    @NotBlank(message = "Currency is required")
    @Schema(example = "BRL")
    String currency,

    @NotNull(message = "Payment method is required")
    @Schema(example = "PIX")
    PaymentMethod method
) {}
