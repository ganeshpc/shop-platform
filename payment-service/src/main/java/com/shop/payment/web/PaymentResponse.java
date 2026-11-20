package com.shop.payment.web;

import java.util.UUID;

public record PaymentResponse(UUID paymentId, String status) {
}
