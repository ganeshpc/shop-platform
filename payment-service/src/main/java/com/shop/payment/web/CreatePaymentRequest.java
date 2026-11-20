package com.shop.payment.web;

import java.math.BigDecimal;

public record CreatePaymentRequest(Long orderId, BigDecimal amount, String currency) {
}
