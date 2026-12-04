package com.payments.api.service;

import com.payments.api.client.GatewayClient;
import com.payments.api.client.dto.GatewayPaymentRequest;
import com.payments.api.client.dto.GatewayPaymentResponse;
import com.payments.api.exception.GatewayException;
import com.payments.api.model.Payment;
import com.payments.api.model.PaymentMethod;
import com.payments.api.model.PaymentStatus;
import com.payments.api.repository.PaymentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private GatewayClient gatewayClient;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    @DisplayName("Should create payment successfully when gateway responds with approved")
    void createPayment_Success() {
        // Arrange
        Payment payment = Payment.builder()
                .amount(BigDecimal.valueOf(100.00))
                .currency("BRL")
                .method(PaymentMethod.PIX)
                .build();

        Payment savedPending = Payment.builder()
                .id(UUID.randomUUID())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .method(payment.getMethod())
                .status(PaymentStatus.PENDING)
                .build();

        GatewayPaymentResponse gatewayResponse = new GatewayPaymentResponse(
                "ext_123", "approved", "pix_qr_code_123", "staging", true, "2026-12-04T12:00:00Z"
        );

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPending);
        when(gatewayClient.createPayment(any(GatewayPaymentRequest.class))).thenReturn(gatewayResponse);

        // Act
        Payment result = paymentService.createPayment(payment);

        // Assert
        assertNotNull(result);
        assertEquals(PaymentStatus.APPROVED, result.getStatus());
        assertEquals("ext_123", result.getExternalId());
        verify(paymentRepository, times(2)).save(any(Payment.class));
    }

    @Test
    @DisplayName("Should mark payment as FAILED when gateway call fails")
    void createPayment_GatewayFailure() {
        // Arrange
        Payment payment = Payment.builder()
                .amount(BigDecimal.valueOf(100.00))
                .currency("BRL")
                .method(PaymentMethod.PIX)
                .build();

        Payment savedPending = Payment.builder()
                .id(UUID.randomUUID())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .method(payment.getMethod())
                .status(PaymentStatus.PENDING)
                .build();

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPending);
        when(gatewayClient.createPayment(any(GatewayPaymentRequest.class))).thenThrow(new RuntimeException("Gateway offline"));

        // Act & Assert
        assertThrows(GatewayException.class, () -> paymentService.createPayment(payment));
        
        verify(paymentRepository, times(2)).save(any(Payment.class));
        assertEquals(PaymentStatus.FAILED, savedPending.getStatus());
        assertEquals("Gateway offline", savedPending.getFailureReason());
    }
}
