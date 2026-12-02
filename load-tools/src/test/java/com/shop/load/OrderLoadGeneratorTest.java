package com.shop.load;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class OrderLoadGeneratorTest {

    @Test
    void medianOfThreeValues() {
        assertEquals(20, OrderLoadGenerator.percentile(List.of(30L, 10L, 20L), 50));
    }

    @Test
    void p99UsesTheNearestRank() {
        List<Long> values = LongStream.rangeClosed(1, 100).boxed().toList();
        assertEquals(99, OrderLoadGenerator.percentile(values, 99));
        assertEquals(95, OrderLoadGenerator.percentile(values, 95));
    }

    @Test
    void emptySampleIsZero() {
        assertEquals(0, OrderLoadGenerator.percentile(List.of(), 99));
    }

    @Test
    void windowKeepsSamplesFromTheLastFiveSeconds() {
        long now = 20_000_000_000L;
        long window = Duration.ofSeconds(5).toNanos();
        List<OrderLoadGenerator.Sample> samples = List.of(
                new OrderLoadGenerator.Sample(now - window - 1, 999),
                new OrderLoadGenerator.Sample(now - window, 40),
                new OrderLoadGenerator.Sample(now - 1_000_000L, 8));

        assertEquals(List.of(40L, 8L), OrderLoadGenerator.latenciesWithin(samples, now, window));
    }
}
