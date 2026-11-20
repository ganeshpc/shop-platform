package com.shop.payment.service;

import com.shop.payment.domain.Payment;
import com.shop.payment.repo.PaymentRepository;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment charge(Long orderId, BigDecimal amount, String currency, double failureRate, long simulatedLatencyMs) {
        String status = ThreadLocalRandom.current().nextDouble() < failureRate ? "DECLINED" : "APPROVED";
        Payment payment = new Payment();
        payment.setId(UUID.randomUUID());
        payment.setOrderId(orderId);
        payment.setAmount(amount);
        payment.setCurrency(currency);
        payment.setStatus(status);
        Payment saved = paymentRepository.save(payment);
        log.info("Charged order {} -> {} ({} ms simulated latency)", orderId, status, simulatedLatencyMs);
        return saved;
    }
}
