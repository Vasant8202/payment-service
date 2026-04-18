package com.vasanth.paymentservice.service;

import com.vasanth.paymentservice.dto.PaymentRequest;
import com.vasanth.paymentservice.dto.PaymentResponse;
import com.vasanth.paymentservice.entity.Payment;
import com.vasanth.paymentservice.entity.PaymentStatus;
import com.vasanth.paymentservice.exception.PaymentNotFoundException;
import com.vasanth.paymentservice.repository.PaymentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private static final String CB_NAME = "paymentGateway";

    private final PaymentRepository paymentRepository;
    private final PaymentGatewayClient gatewayClient;

    @Transactional
    @CircuitBreaker(name = CB_NAME, fallbackMethod = "createPaymentFallback")
    @CacheEvict(value = "payments", key = "'user:' + #request.userId")
    public PaymentResponse createPayment(PaymentRequest request) {
        String transactionId = UUID.randomUUID().toString();
        log.info("Creating payment txnId={} userId={} amount={}",
                transactionId, request.getUserId(), request.getAmount());

        boolean gatewayOk = gatewayClient.authorize(transactionId, request.getAmount());

        Payment payment = Payment.builder()
                .transactionId(transactionId)
                .userId(request.getUserId())
                .amount(request.getAmount())
                .currency(request.getCurrency().toUpperCase())
                .status(gatewayOk ? PaymentStatus.SUCCESS : PaymentStatus.FAILED)
                .build();

        Payment saved = paymentRepository.save(payment);
        return PaymentResponse.from(saved);
    }

    @SuppressWarnings("unused")
    private PaymentResponse createPaymentFallback(PaymentRequest request, Throwable ex) {
        log.warn("Circuit breaker fallback for userId={} : {}", request.getUserId(), ex.toString());
        Payment pending = Payment.builder()
                .transactionId(UUID.randomUUID().toString())
                .userId(request.getUserId())
                .amount(request.getAmount())
                .currency(request.getCurrency().toUpperCase())
                .status(PaymentStatus.PENDING)
                .build();
        return PaymentResponse.from(paymentRepository.save(pending));
    }

    @Cacheable(value = "payments", key = "#id")
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + id));
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getPaymentsByUser(Long userId, Pageable pageable) {
        return paymentRepository.findByUserId(userId, pageable)
                .map(PaymentResponse::from);
    }
}
