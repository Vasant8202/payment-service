package com.vasanth.paymentservice.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Thin abstraction over the external payment gateway (e.g. a third-party
 * processor). In this demo it always authorizes; replace the implementation
 * with a real RestTemplate/WebClient call when wiring up a real gateway.
 */
@Component
public class PaymentGatewayClient {

    public boolean authorize(String transactionId, BigDecimal amount) {
        // In production: call external HTTP API via WebClient/RestTemplate
        // and handle timeouts, retries, and idempotency using transactionId.
        return amount != null && amount.signum() > 0;
    }
}
