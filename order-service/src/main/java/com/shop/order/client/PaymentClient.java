package com.shop.order.client;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@Component
public class PaymentClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public PaymentClient(RestTemplate restTemplate, @Value("${payment.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public PaymentResult charge(Long orderId, BigDecimal amount, String currency) {
        return doCharge(orderId, amount, currency);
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

    private record ChargeRequest(Long orderId, BigDecimal amount, String currency) {
    }

    private record ChargeResponse(UUID paymentId, String status) {
    }
}
