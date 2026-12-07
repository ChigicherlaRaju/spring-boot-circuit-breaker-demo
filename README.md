# <center> Spring Boot 4 + Spring Cloud Circuit Breaker (Resilience4j) — Imperative Demo

A standard imperative (**Spring MVC**) reference project demonstrating how to protect downstream calls using **Spring Cloud Circuit Breaker** (`spring-cloud-starter-circuitbreaker-resilience4j`) with a Java `Customizer<Resilience4JCircuitBreakerFactory>` bean.

---

## Tech Stack

* **Java:** 25
* **Spring Boot:** 4.2.0 (Spring MVC + Actuator)
* **Spring Cloud:** 2026.0.0 (`spring-cloud-starter-circuitbreaker-resilience4j`)
* **Build Tool:** Maven

---

## Project Structure

```text
spring-boot-circuit-breaker-demo/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/raju/learning/
    │   │   ├── CircuitBreakerDemoApplication.java
    │   │   ├── config/
    │   │   │   └── CircuitBreakerConfiguration.java
    │   │   ├── controller/
    │   │   │   └── OrderController.java
    │   │   └── service/
    │   │       └── InventoryService.java
    │   └── resources/
    │       └── application.yaml
    └── test/
        └── java/com/example/sccbimperative/
            └── InventoryServiceCircuitBreakerTest.java
```

---

## Circuit Breaker & Timeout Configuration

Configured programmatically in `CircuitBreakerConfiguration.java` via `Customizer<Resilience4JCircuitBreakerFactory>`:

| Setting                                 | Default (`defaultCustomizer`) | `inventoryService` Customizer | Description                                            |
|:----------------------------------------|:------------------------------|:------------------------------|:-------------------------------------------------------|
| `timeoutDuration`                       | `4s`                          | `4s`                          | Max time allowed before triggering `TimeoutException`  |
| `slidingWindowSize`                     | `100` calls                   | `10` calls                    | Number of calls recorded to calculate failure rate     |
| `minimumNumberOfCalls`                  | `100` calls                   | `5` calls                     | Minimum calls required before circuit can trip         |
| `failureRateThreshold`                  | `50%`                         | `50%`                         | Failure percentage threshold to open the circuit       |
| `waitDurationInOpenState`               | `60s`                         | `10s`                         | Time circuit stays `OPEN` before moving to `HALF_OPEN` |
| `permittedNumberOfCallsInHalfOpenState` | `10` calls                    | `3` calls                     | Test calls allowed in `HALF_OPEN` state                |

---

## Prerequisites & Running the App

1. **Prerequisites:** Java 25 and Maven 3.10+
2. **Build & Run:**
   ```bash
   mvn spring-boot:run
   ```
3. The server starts on **`http://localhost:8080`**.

---

## API Endpoint

### `GET /api/orders/stock/{productId}`

Checks product stock with optional query parameters to simulate downstream latency or failures.

| Parameter            | Type      | Default | Description                                    |
|:---------------------|:----------|:--------|:-----------------------------------------------|
| `productId` *(path)* | `String`  | —       | Product identifier (e.g., `SKU-123`)           |
| `fail` *(query)*     | `boolean` | `false` | Simulates a downstream `500` error when `true` |
| `delayMs` *(query)*  | `long`    | `0`     | Simulates downstream latency in milliseconds   |

---

## Manual Testing Guide (`curl`)

### 1. Normal Successful Request (`CLOSED` State)

```bash
curl "http://localhost:8080/api/orders/stock/SKU-123"
```

**Expected Output:**

```text
Product [SKU-123] is IN STOCK (42 units available)
```

### 2. Verify 4-Second TimeLimiter Timeout

Pass `delayMs=5000` (exceeds the 4-second `TimeLimiterConfig` threshold):

```bash
curl "http://localhost:8080/api/orders/stock/SKU-123?delayMs=5000"
```

**Expected Output (after ~4 seconds):**

```text
FALLBACK (Timeout > 4s): Inventory service took too long for [SKU-123]
```

### 3. Trip the Circuit Breaker (`CLOSED` -> `OPEN`)

Send 5 failing requests to satisfy `minimumNumberOfCalls=5` and `failureRateThreshold=50%`:

```bash
for i in {1..5}; do
  curl "http://localhost:8080/api/orders/stock/SKU-123?fail=true"
  echo ""
done
```

**Expected Output (5 times):**

```text
FALLBACK (Service Error): Could not fetch live stock for [SKU-123]
```

### 4. Verify Fast-Fail Behavior (`OPEN` State)

Immediately send a healthy request (`fail=false`) while the circuit is `OPEN`:

```bash
curl "http://localhost:8080/api/orders/stock/SKU-123?fail=false"
```

**Expected Output (returns immediately without executing downstream logic):**

```text
FALLBACK (Circuit OPEN): Stock check temporarily unavailable for [SKU-123]
```

### 5. Recover the Circuit (`OPEN` -> `HALF_OPEN` -> `CLOSED`)

1. Wait **10 seconds** (`waitDurationInOpenState = 10s`).
2. Send **3 successful requests** (`permittedNumberOfCallsInHalfOpenState = 3`):
   ```bash
   for i in {1..3}; do
     curl "http://localhost:8080/api/orders/stock/SKU-123?fail=false"
     echo ""
   done
   ```
3. The circuit transitions back to `CLOSED` and resumes normal traffic.

---

## Automated Testing

Run the integration test suite with Maven:

```bash
mvn test
```
