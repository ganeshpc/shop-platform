package com.shop.payment;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentSettings {

    private final AtomicLong latencyMs;
    private final AtomicReference<Double> failureRate;

    public PaymentSettings(
            @Value("${payment.simulated-latency-ms}") long latencyMs,
            @Value("${payment.failure-rate}") double failureRate) {
        this.latencyMs = new AtomicLong(latencyMs);
        this.failureRate = new AtomicReference<>(failureRate);
    }

    public long latencyMs() {
        return latencyMs.get();
    }

    public void latencyMs(long millis) {
        latencyMs.set(millis);
    }

    public double failureRate() {
        return failureRate.get();
    }

    public void failureRate(double rate) {
        failureRate.set(rate);
    }
}
