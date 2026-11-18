package com.shop.order.web;

import com.shop.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        Long id,
        String customerId,
        BigDecimal totalAmount,
        String currency,
        OrderStatus status,
        UUID paymentId,
        List<Item> items,
        Instant createdAt) {

    public record Item(Long id, String sku, int quantity, BigDecimal unitPrice) {
    }
}
