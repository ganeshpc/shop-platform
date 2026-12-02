# shop-platform

Two services:

- **order-service** (port 8081) creates orders and charges them through payment-service.
- **payment-service** (port 8082) records a payment and answers APPROVED or DECLINED.

## Prerequisites

- JDK 21
- Docker

## Run

Start Postgres:

```bash
docker compose up -d
```

Then start both applications with the IntelliJ compound run configuration **All services**
(or run `OrderServiceApplication` and `PaymentServiceApplication` separately).

The `docker-compose up` run configuration expects an IntelliJ Docker connection named `Docker`.

Flyway applies the database migrations on startup.

## Endpoints

### Orders — `http://localhost:8081`

| Method | Path | Description |
|---|---|---|
| POST | `/orders` | Create an order and charge it |
| GET | `/orders/{id}` | Fetch one order |
| GET | `/orders?customerId=` | List orders for a customer |

### Payments — `http://localhost:8082`

| Method | Path | Description |
|---|---|---|
| POST | `/payments` | Record a charge for an order |
| GET | `/payments?orderId=` | List payments for an order |
| PUT | `/admin/latency` | Set simulated latency, body `{"ms": 3000}` |
| PUT | `/admin/failure-rate` | Set the decline fraction, body `{"rate": 0.2}` |
| GET | `/admin/settings` | Current latency and failure rate |

Sample requests are in `http/`. Use the `local` environment in the IntelliJ HTTP Client.

## Load generator

Module `load-tools`, main class `com.shop.load.OrderLoadGenerator`.

IntelliJ run configurations:

- **Load - 30 writers 20s**
- **Load - probe only** (`--writers=0 --duration=15`)

Arguments, with defaults:

```text
--writers=30 --duration=20 --probeIntervalMs=200 --baseUrl=http://localhost:8081
```

`writers` virtual threads post new orders until `duration` seconds have elapsed.
One probe thread calls `GET /orders/1` every `probeIntervalMs`.

Once a second it prints a line like:

```text
t=07s | POST ok=12 err=0 inflight=30 p99(5s)=3012ms | GET probe p50(5s)=8ms p99(5s)=4980ms err=3
```

- `ok` / `err` — POSTs finished since the start, and how many of those failed
- `inflight` — POSTs still waiting for a response
- `(5s)` — latency for calls that finished in the last 5 seconds
- probe `err` — probe calls that failed since the start

When the run finishes it prints a summary for the whole run: POST (total, ok, 4xx, 5xx, calls that gave up, p50, p99)
and the probe (total, ok, errors, p50, p95, p99).

## Build

```bash
./mvnw clean verify
```
