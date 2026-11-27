package com.shop.order.client;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
public class PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public PaymentClient(RestTemplate restTemplate, @Value("${payment.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public PaymentResult charge(Long orderId, BigDecimal amount, String currency) {
        int attempts = 0;
        while (true) {
            try {
                attempts++;
                return doCharge(orderId, amount, currency);
            } catch (ResourceAccessException e) {
                if (attempts >= 3) {
                    throw new PaymentUnavailableException("Payment service unavailable", e);
                }
                log.warn("Payment call failed (attempt {}), retrying", attempts);
                sleepQuietly(200);
            }
        }
    }

    private PaymentResult doCharge(Long orderId, BigDecimal amount, String currency) {
        try {
            ChargeResponse payload = restTemplate.postForObject(
                    baseUrl + "/payments",
                    new ChargeRequest(orderId, amount, currency),
                    ChargeResponse.class);
            boolean approved = payload != null && "APPROVED".equals(payload.status());
            UUID paymentId = payload == null ? null : payload.paymentId();
            return new PaymentResult(approved, paymentId);
        } catch (HttpStatusCodeException e) {
            return new PaymentResult(false, null);
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private record ChargeRequest(Long orderId, BigDecimal amount, String currency) {
    }

    private record ChargeResponse(UUID paymentId, String status) {
    }
}
