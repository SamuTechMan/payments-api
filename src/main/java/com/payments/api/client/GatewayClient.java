package com.payments.api.client;

import com.payments.api.client.dto.GatewayPaymentRequest;
import com.payments.api.client.dto.GatewayPaymentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
@Slf4j
public class GatewayClient {

    private final RestClient gatewayRestClient;

    @Value("${gateway.api.url:https://juntosefaz.com.br}")
    private String gatewayApiUrl;

    public GatewayPaymentResponse createPayment(GatewayPaymentRequest request) {
        String cleanUrl = gatewayApiUrl != null ? gatewayApiUrl.trim().replaceAll("/+$", "") : "https://www.juntosefaz.com.br/gateway/api/v1/payments";
        String fullUrl;
        if (cleanUrl.endsWith("/gateway/api/v1/payments")) {
            fullUrl = cleanUrl;
        } else if (cleanUrl.endsWith("/gateway/api/v1")) {
            fullUrl = cleanUrl + "/payments";
        } else {
            fullUrl = cleanUrl + "/gateway/api/v1/payments";
        }

        URI targetUri = URI.create(fullUrl);
        log.info("Sending payment request to gateway URL {}: {}", targetUri, request);

        return gatewayRestClient.post()
                .uri(targetUri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    String body = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    log.error("Gateway client error on URL {}: {} {} - Body: {}", req.getURI(), res.getStatusCode(), res.getStatusText(), body);
                    throw new RuntimeException("Gateway client error: " + res.getStatusCode() + " " + res.getStatusText());
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                    String body = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    log.error("Gateway server error on URL {}: {} {} - Body: {}", req.getURI(), res.getStatusCode(), res.getStatusText(), body);
                    throw new RuntimeException("Gateway server error: " + res.getStatusCode() + " " + res.getStatusText());
                })
                .body(GatewayPaymentResponse.class);
    }
}
