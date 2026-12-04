package com.payments.api.service;

import com.payments.api.client.GatewayClient;
import com.payments.api.client.dto.GatewayPaymentRequest;
import com.payments.api.client.dto.GatewayPaymentResponse;
import com.payments.api.exception.GatewayException;
import com.payments.api.exception.PaymentNotFoundException;
import com.payments.api.model.Payment;
import com.payments.api.model.PaymentStatus;
import com.payments.api.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final GatewayClient gatewayClient;

    @Transactional
    public Payment createPayment(Payment payment) {
        log.info("Creating new payment: {} {}", payment.getAmount(), payment.getCurrency());
        
        // 1. Save initially as PENDING
        payment.setStatus(PaymentStatus.PENDING);
        Payment savedPayment = paymentRepository.save(payment);

        try {
            // 2. Call gateway
            GatewayPaymentRequest gatewayRequest = new GatewayPaymentRequest(
                    savedPayment.getAmount(),
                    savedPayment.getCurrency(),
                    savedPayment.getMethod().name().toLowerCase()
            );
            
            GatewayPaymentResponse gatewayResponse = gatewayClient.createPayment(gatewayRequest);
            if (gatewayResponse == null || gatewayResponse.id() == null || gatewayResponse.status() == null) {
                throw new GatewayException("Invalid or empty response received from external gateway");
            }
            // 3. Update with gateway response
            savedPayment.setExternalId(gatewayResponse.id());
            savedPayment.setStatus(mapStatus(gatewayResponse.status()));
            savedPayment.setPixCode(gatewayResponse.pixCode());
            
            return paymentRepository.save(savedPayment);
        } catch (Exception e) {
            log.error("Error communicating with gateway for payment {}: {}", savedPayment.getId(), e.getMessage());
            savedPayment.setStatus(PaymentStatus.FAILED);
            savedPayment.setFailureReason(e.getMessage());
            paymentRepository.save(savedPayment);
            throw new GatewayException("Failed to process payment with external gateway: " + e.getMessage());
        }
    }

    public Payment getPaymentById(UUID id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found with id: " + id));
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    private PaymentStatus mapStatus(String gatewayStatus) {
        if (gatewayStatus == null) {
            return PaymentStatus.FAILED;
        }
        return switch (gatewayStatus.toLowerCase()) {
            case "approved", "completed" -> PaymentStatus.APPROVED;
            case "pending" -> PaymentStatus.PENDING;
            case "canceled" -> PaymentStatus.CANCELED;
            default -> PaymentStatus.FAILED;
        };
    }
}
