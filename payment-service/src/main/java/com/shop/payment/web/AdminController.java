package com.shop.payment.web;

import com.shop.payment.PaymentSettings;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final PaymentSettings settings;

    public AdminController(PaymentSettings settings) {
        this.settings = settings;
    }

    @PutMapping("/latency")
    public Map<String, Long> latency(@RequestBody LatencyUpdate update) {
        settings.latencyMs(update.ms());
        return Map.of("ms", settings.latencyMs());
    }

    @PutMapping("/failure-rate")
    public Map<String, Double> failureRate(@RequestBody FailureRateUpdate update) {
        settings.failureRate(update.rate());
        return Map.of("rate", settings.failureRate());
    }

    @GetMapping("/settings")
    public Map<String, Object> settings() {
        return Map.of(
                "simulatedLatencyMs", settings.latencyMs(),
                "failureRate", settings.failureRate());
    }

    public record LatencyUpdate(long ms) {
    }

    public record FailureRateUpdate(double rate) {
    }
}
