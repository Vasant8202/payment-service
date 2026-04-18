# payment-service

Real-time payment processing microservice built with **Spring Boot 3**, **MySQL**, **Redis**, **Resilience4j (Circuit Breaker)**, and **Docker**.

## Features

- REST APIs to create and query payments
- Persistent storage with Spring Data JPA + MySQL
- Redis caching for frequently read payment lookups
- Circuit Breaker around the external payment gateway (Resilience4j)
- Bean validation on request bodies
- Centralized error handling with `@RestControllerAdvice`
- Pagination for listing payments by user
- Unit tests with JUnit 5 + Mockito
- Multi-stage `Dockerfile` and `docker-compose.yml` for local runs

## Tech stack

| Layer          | Technology                      |
|----------------|---------------------------------|
| Language       | Java 17                         |
| Framework      | Spring Boot 3.2                 |
| Persistence    | Spring Data JPA, Hibernate      |
| Database       | MySQL 8 (H2 for tests)          |
| Cache          | Redis 7                         |
| Resilience     | Resilience4j Circuit Breaker    |
| Build          | Maven                           |
| Tests          | JUnit 5, Mockito, AssertJ       |
| Container      | Docker, Docker Compose          |

## Run locally (with Docker Compose)

```bash
docker compose up --build
```

App will start on `http://localhost:8080`.

## Run without Docker

Requires a running MySQL (port 3306, db `payments`, user `root`/`root`) and Redis (port 6379).

```bash
mvn spring-boot:run
```

## Example requests

```bash
# Create a payment
curl -X POST http://localhost:8080/api/v1/payments \
  -H 'Content-Type: application/json' \
  -d '{"userId": 1, "amount": 99.50, "currency": "USD"}'

# Fetch a payment by id (served from Redis on subsequent reads)
curl http://localhost:8080/api/v1/payments/1

# List payments for a user (paginated)
curl "http://localhost:8080/api/v1/payments/users/1?page=0&size=10&sort=createdAt,desc"
```

## Run tests

```bash
mvn test
```

## Project layout

```
src/main/java/com/vasanth/paymentservice
├── PaymentServiceApplication.java
├── config/           # RedisConfig
├── controller/       # REST endpoints
├── dto/              # Request / response models
├── entity/           # JPA entities and enums
├── exception/        # Custom exceptions + global handler
├── repository/       # Spring Data JPA repositories
└── service/          # Business logic + gateway client
```

## Notes on the architecture

- The `PaymentGatewayClient` is intentionally a thin abstraction — replace the
  body of `authorize()` with a real WebClient/RestTemplate call to your
  third-party processor when wiring this to production.
- Circuit Breaker wraps `createPayment`; if the gateway starts failing above
  the configured threshold, subsequent calls short-circuit to the
  `createPaymentFallback` method which returns a `PENDING` payment so the
  caller gets a fast, deterministic response.
- The Redis cache is used for single-payment lookups via `@Cacheable`, and the
  user-payments cache is evicted whenever a new payment is created for that
  user.
