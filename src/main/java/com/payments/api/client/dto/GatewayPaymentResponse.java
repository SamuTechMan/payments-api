package com.payments.api.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GatewayPaymentResponse(
    String id,
    String status,
    String pix_code,
    String environment,
    Boolean simulated,
    String created_at
) {
    public String pixCode() {
        return pix_code;
    }

    public String createdAt() {
        return created_at;
    }
}
