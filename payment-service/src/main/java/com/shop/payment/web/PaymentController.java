package com.shop.payment.web;

import com.shop.payment.PaymentSettings;
import com.shop.payment.domain.Payment;
import com.shop.payment.repo.PaymentRepository;
import com.shop.payment.service.PaymentService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final PaymentSettings settings;

    public PaymentController(
            PaymentService paymentService, PaymentRepository paymentRepository, PaymentSettings settings) {
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.settings = settings;
    }

    @PostMapping("/payments")
    public ResponseEntity<PaymentResponse> create(@RequestBody CreatePaymentRequest request) throws InterruptedException {
        long latency = settings.latencyMs();
        Thread.sleep(latency);
        Payment payment = paymentService.charge(
                request.orderId(), request.amount(), request.currency(), settings.failureRate(), latency);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new PaymentResponse(payment.getId(), payment.getStatus()));
    }

    @GetMapping("/payments")
    public List<PaymentSummary> list(@RequestParam Long orderId) {
        return paymentRepository.findByOrderIdOrderByCreatedAtAsc(orderId).stream()
                .map(payment -> new PaymentSummary(
                        payment.getId(),
                        payment.getOrderId(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getStatus(),
                        payment.getCreatedAt()))
                .toList();
    }
}
