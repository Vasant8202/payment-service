package com.vasanth.paymentservice.service;

import com.vasanth.paymentservice.dto.PaymentRequest;
import com.vasanth.paymentservice.dto.PaymentResponse;
import com.vasanth.paymentservice.entity.Payment;
import com.vasanth.paymentservice.entity.PaymentStatus;
import com.vasanth.paymentservice.exception.PaymentNotFoundException;
import com.vasanth.paymentservice.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentGatewayClient gatewayClient;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void createPayment_success_returnsSuccessResponse() {
        PaymentRequest request = PaymentRequest.builder()
                .userId(42L)
                .amount(new BigDecimal("100.00"))
                .currency("usd")
                .build();

        when(gatewayClient.authorize(anyString(), any(BigDecimal.class))).thenReturn(true);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentResponse response = paymentService.createPayment(request);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(response.getUserId()).isEqualTo(42L);
        assertThat(response.getCurrency()).isEqualTo("USD");
        assertThat(response.getAmount()).isEqualByComparingTo("100.00");
    }

    @Test
    void createPayment_gatewayDeclines_returnsFailed() {
        PaymentRequest request = PaymentRequest.builder()
                .userId(7L)
                .amount(new BigDecimal("10.00"))
                .currency("INR")
                .build();

        when(gatewayClient.authorize(anyString(), any(BigDecimal.class))).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse response = paymentService.createPayment(request);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void getPayment_notFound_throws() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.getPayment(99L))
                .isInstanceOf(PaymentNotFoundException.class)
                .hasMessageContaining("99");
    }
}
