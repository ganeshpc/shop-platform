package com.shop.load;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class OrderLoadGenerator {

    private final int writers;
    private final int durationSeconds;
    private final int probeIntervalMs;
    private final String baseUrl;
    private final HttpClient httpClient;
    private final AtomicBoolean stop = new AtomicBoolean();
    private final AtomicInteger inflight = new AtomicInteger();
    private final AtomicInteger postOk = new AtomicInteger();
    private final AtomicInteger post4xx = new AtomicInteger();
    private final AtomicInteger post5xx = new AtomicInteger();
    private final AtomicInteger postTimeouts = new AtomicInteger();
    private final AtomicInteger postOther = new AtomicInteger();
    private final AtomicInteger probeOk = new AtomicInteger();
    private final AtomicInteger probeErr = new AtomicInteger();
    private final ConcurrentLinkedQueue<Sample> postLatencies = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<Sample> probeLatencies = new ConcurrentLinkedQueue<>();
    private static final long LIVE_WINDOW_NANOS = Duration.ofSeconds(5).toNanos();

    public static void main(String[] args) throws InterruptedException {
        int writers = 30;
        int durationSeconds = 20;
        int probeIntervalMs = 200;
        String baseUrl = "http://localhost:8081";
        for (String arg : args) {
            if (arg.startsWith("--writers=")) {
                writers = Integer.parseInt(arg.substring("--writers=".length()));
            } else if (arg.startsWith("--duration=")) {
                durationSeconds = Integer.parseInt(arg.substring("--duration=".length()));
            } else if (arg.startsWith("--probeIntervalMs=")) {
                probeIntervalMs = Integer.parseInt(arg.substring("--probeIntervalMs=".length()));
            } else if (arg.startsWith("--baseUrl=")) {
                baseUrl = arg.substring("--baseUrl=".length());
            }
        }
        new OrderLoadGenerator(writers, durationSeconds, probeIntervalMs, baseUrl).run();
    }

    OrderLoadGenerator(int writers, int durationSeconds, int probeIntervalMs, String baseUrl) {
        this.writers = writers;
        this.durationSeconds = durationSeconds;
        this.probeIntervalMs = probeIntervalMs;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    void run() throws InterruptedException {
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < writers; i++) {
            threads.add(Thread.ofVirtual().start(this::writerLoop));
        }
        threads.add(Thread.ofVirtual().start(this::probeLoop));

        for (int second = 1; second <= durationSeconds; second++) {
            Thread.sleep(1000);
            printLive(second);
        }
        stop.set(true);
        for (Thread thread : threads) {
            thread.join();
        }
        printSummary();
    }

    private void writerLoop() {
        while (!stop.get()) {
            inflight.incrementAndGet();
            long start = System.nanoTime();
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/orders"))
                        .timeout(Duration.ofSeconds(30))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(orderJson()))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                recordPost(start);
                int code = response.statusCode();
                if (code >= 200 && code < 300) {
                    postOk.incrementAndGet();
                } else if (code >= 400 && code < 500) {
                    post4xx.incrementAndGet();
                } else if (code >= 500 && code < 600) {
                    post5xx.incrementAndGet();
                } else {
                    postOther.incrementAndGet();
                }
            } catch (HttpTimeoutException e) {
                recordPost(start);
                postTimeouts.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                postOther.incrementAndGet();
                return;
            } catch (Exception e) {
                recordPost(start);
                postOther.incrementAndGet();
            } finally {
                inflight.decrementAndGet();
            }
        }
    }

    private void probeLoop() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/orders/1"))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        while (!stop.get()) {
            long start = System.nanoTime();
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                recordProbe(start);
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    probeOk.incrementAndGet();
                } else {
                    probeErr.incrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                probeErr.incrementAndGet();
                return;
            } catch (Exception e) {
                recordProbe(start);
                probeErr.incrementAndGet();
            }
            sleepProbeInterval();
        }
    }

    private void sleepProbeInterval() {
        long deadline = System.nanoTime() + Duration.ofMillis(probeIntervalMs).toNanos();
        while (!stop.get() && System.nanoTime() < deadline) {
            long remainingMs = Duration.ofNanos(deadline - System.nanoTime()).toMillis();
            if (remainingMs <= 0) {
                return;
            }
            try {
                Thread.sleep(Math.min(remainingMs, 50));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void printLive(int second) {
        long now = System.nanoTime();
        List<Long> posts = latenciesWithin(postLatencies, now, LIVE_WINDOW_NANOS);
        List<Long> probe = latenciesWithin(probeLatencies, now, LIVE_WINDOW_NANOS);
        int err = post4xx.get() + post5xx.get() + postTimeouts.get() + postOther.get();
        System.out.printf(
                "t=%02ds | POST ok=%d err=%d inflight=%d p99(5s)=%dms | GET probe p50(5s)=%dms p99(5s)=%dms err=%d%n",
                second,
                postOk.get(),
                err,
                inflight.get(),
                percentile(posts, 99),
                percentile(probe, 50),
                percentile(probe, 99),
                probeErr.get());
    }

    private void printSummary() {
        int postTotal = postOk.get() + post4xx.get() + post5xx.get() + postTimeouts.get() + postOther.get();
        int probeTotal = probeOk.get() + probeErr.get();
        List<Long> posts = allLatencies(postLatencies);
        List<Long> probes = allLatencies(probeLatencies);
        System.out.println();
        System.out.println("POST");
        System.out.printf("  total     %d%n", postTotal);
        System.out.printf("  ok        %d%n", postOk.get());
        System.out.printf("  4xx       %d%n", post4xx.get());
        System.out.printf("  5xx       %d%n", post5xx.get());
        System.out.printf("  timeouts  %d%n", postTimeouts.get());
        if (postOther.get() > 0) {
            System.out.printf("  other     %d%n", postOther.get());
        }
        System.out.printf("  p50       %dms%n", percentile(posts, 50));
        System.out.printf("  p99       %dms%n", percentile(posts, 99));
        System.out.println("GET probe");
        System.out.printf("  total     %d%n", probeTotal);
        System.out.printf("  ok        %d%n", probeOk.get());
        System.out.printf("  errors    %d%n", probeErr.get());
        System.out.printf("  p50       %dms%n", percentile(probes, 50));
        System.out.printf("  p95       %dms%n", percentile(probes, 95));
        System.out.printf("  p99       %dms%n", percentile(probes, 99));
    }

    record Sample(long atNanos, long latencyMs) {}

    static List<Long> latenciesWithin(Iterable<Sample> samples, long nowNanos, long windowNanos) {
        List<Long> values = new ArrayList<>();
        for (Sample sample : samples) {
            if (nowNanos - sample.atNanos() <= windowNanos) {
                values.add(sample.latencyMs());
            }
        }
        return values;
    }

    private void recordPost(long startNanos) {
        postLatencies.add(new Sample(System.nanoTime(), elapsedMs(startNanos)));
    }

    private void recordProbe(long startNanos) {
        probeLatencies.add(new Sample(System.nanoTime(), elapsedMs(startNanos)));
    }

    private static List<Long> allLatencies(Iterable<Sample> samples) {
        List<Long> values = new ArrayList<>();
        for (Sample sample : samples) {
            values.add(sample.latencyMs());
        }
        return values;
    }

    static long percentile(List<Long> values, double percent) {
        if (values.isEmpty()) {
            return 0;
        }
        List<Long> sorted = new ArrayList<>(values);
        sorted.sort(Long::compareTo);
        int index = (int) Math.ceil(percent / 100.0 * sorted.size()) - 1;
        if (index < 0) {
            index = 0;
        }
        if (index >= sorted.size()) {
            index = sorted.size() - 1;
        }
        return sorted.get(index);
    }

    private static long elapsedMs(long startNanos) {
        return Math.max(0, Duration.ofNanos(System.nanoTime() - startNanos).toMillis());
    }

    private static String orderJson() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String customer = "cust-00" + (1 + random.nextInt(5));
        int lines = 1 + random.nextInt(3);
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < lines; i++) {
            if (i > 0) {
                items.append(',');
            }
            int cents = 100 + random.nextInt(4000);
            items.append("{\"sku\":\"SKU-")
                    .append(100 + random.nextInt(900))
                    .append("\",\"quantity\":")
                    .append(1 + random.nextInt(3))
                    .append(",\"unitPrice\":")
                    .append(cents / 100)
                    .append('.')
                    .append(String.format("%02d", cents % 100))
                    .append('}');
        }
        return "{\"customerId\":\"" + customer + "\",\"currency\":\"USD\",\"items\":[" + items + "]}";
    }
}
