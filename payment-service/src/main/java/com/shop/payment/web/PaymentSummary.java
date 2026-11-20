package com.shop.payment.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentSummary(
        UUID id,
        Long orderId,
        BigDecimal amount,
        String currency,
        String status,
        Instant createdAt) {
}
