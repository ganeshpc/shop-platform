package com.shop.order.client;

import java.util.UUID;

public record PaymentResult(boolean approved, UUID paymentId) {
}
