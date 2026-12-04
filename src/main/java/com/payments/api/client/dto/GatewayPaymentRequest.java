package com.payments.api.client.dto;

import java.math.BigDecimal;

public record GatewayPaymentRequest(
    BigDecimal amount,
    String currency,
    String method
) {}
