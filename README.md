<h1 align="center">Distributed Digital Banking Platform (Microservices)</h1>

<p align="center">
  A cloud-native, fault-tolerant digital banking backend built with <strong>Java 17</strong>, <strong>Spring Boot 3</strong>, and <strong>Spring Cloud</strong>—featuring API Gateway OAuth2/JWT security, Netflix Eureka service discovery, centralized configuration, polyglot persistence, Redis caching, Resilience4j circuit breakers, Apache Kafka event streaming, and full observability via Zipkin, Prometheus, and Grafana.
</p>

<details>
  <summary><h2>Table of Contents</h2></summary>

<img align="right" src="./docs/readme-assets/building-icon.png" width="360">

* [About](#about)
* [Solution Architecture](#solution-architecture)
* [Microservices](#microservices)
* [How to Build & Run](#how-to-build--run)
* [Technologies Used](#technologies-used)
* [API Documentation](#api-documentation)
* [Testing](#testing)
  * [Automated Testing](#automated-testing)
  * [Manual Testing with Postman](#manual-testing-with-postman)
* [Monitoring & Observability](#monitoring--observability)
  * [Zipkin](#zipkin)
  * [Prometheus](#prometheus)
  * [Grafana](#grafana)
* [License](#license)

</details>

---

## About

**Distributed Digital Banking Platform** implements a modular, loosely coupled microservices architecture for core banking workflows: account management, asset availability verification, transaction processing, and asynchronous event-driven notifications.

Each microservice owns its domain logic and dedicated database while leveraging shared cross-cutting infrastructure for configuration, discovery, security, caching, resilience, and observability.

---

## Solution Architecture

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/readme-assets/high-level-architecture-dark.png">
  <img src="./docs/readme-assets/high-level-architecture.png" alt="High-Level Architecture">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/readme-assets/high-level-architecture-legend-dark.png">
  <img src="./docs/readme-assets/high-level-architecture-legend.png" alt="Architecture Legend">
</picture>

### Key Architectural Patterns

- **API Gateway & OAuth2 Security (`api-gateway`):** Single reactive entry point (Spring Cloud Gateway on WebFlux) that terminates requests, verifies **Auth0 RS256 JWT** tokens against JWKS, and routes dynamically via Eureka (`lb://service-name`).
- **Service Discovery (`discovery-server`):** Netflix Eureka registry allowing microservices to register and discover one another dynamically without hardcoded hosts or ports.
- **Centralized Configuration (`config-server`):** Serves environment-specific configurations (`default` and `docker` profiles) from `./config-files`.
- **Database per Microservice (Polyglot Persistence):**
  - `account-api` → **MongoDB** (document store for flexible account records)
  - `transaction-api` → **PostgreSQL** (ACID relational ledger for transactions & line items)
  - `asset-management-api` → **MySQL** (structured inventory store for financial assets)
- **Cache-Aside Pattern (`Redis`):** `account-api` uses `RedisTemplate` with a custom `BigDecimal` serializer (`CustomBigDecimalRedisSerializer`) and explicit write invalidation; `asset-management-api` and `transaction-api` use Spring Cache (`@Cacheable` / `@CacheEvict`).
- **Circuit Breaker & Fault Tolerance (`Resilience4j`):** `transaction-api` wraps `OpenFeign` calls to `asset-management-api` with `@CircuitBreaker`, `@TimeLimiter`, `@Retry`, and a graceful fallback to prevent cascading failures.
- **Event-Driven Architecture (`Apache Kafka` in KRaft Mode):** `transaction-api` publishes `TransactionEvent` messages to `notificationTopic`, consumed asynchronously by `notification-api` (KRaft mode removes the Zookeeper dependency).
- **Distributed Tracing & Metrics:** Micrometer Tracing (Brave) reports 100%-sampled request spans to **Zipkin**, while Spring Boot Actuator exposes `/actuator/prometheus` scraped by **Prometheus** and visualized in **Grafana**.

---

## Microservices

1. **`account-api`** — Manages customer bank accounts (`POST`, `GET`, `DELETE /api/account`), generates IBANs, caches responses in Redis, and persists to MongoDB.
2. **`transaction-api`** — Processes transactions (`POST /api/transaction`), verifies asset availability synchronously via OpenFeign + Resilience4j, persists records in PostgreSQL, and publishes `TransactionEvent` to Kafka.
3. **`asset-management-api`** — Exposes asset availability (`GET /api/asset-management?assetCode=...`) backed by MySQL and Redis caching.
4. **`notification-api`** — Stateless Kafka consumer listening to `notificationTopic` to handle transaction notification events asynchronously.
5. **`api-gateway`** — Reactive gateway handling Auth0 JWT validation and Eureka-backed load-balanced routing.
6. **`config-server`** — Centralized Spring Cloud Config Server serving `./config-files`.
7. **`discovery-server`** — Netflix Eureka Server secured with Spring Security Basic Auth.

---

## How to Build & Run

### Option 1: Run Everything with Docker Compose
1. Ensure **Java 17**, **Maven 3.9+**, and **Docker Desktop** are installed and running.
2. Build the 7 microservice container images locally via Google Jib:
   ```bash
   mvn compile jib:dockerBuild
   ```
3. Start all 15 containers (microservices, databases, Redis, Kafka, Zipkin, Prometheus, Grafana):
   ```bash
   docker compose up -d
   ```
4. Check container status:
   ```bash
   docker compose ps
   ```
5. Stop all containers:
   ```bash
   docker compose down
   ```

### Option 2: Run Microservices Locally in IDE (Infra in Docker)
1. Start only the infrastructure services (MongoDB, MySQL, PostgreSQL, Redis, Kafka, Zipkin):
   ```bash
   docker compose -f docker-compose-infrastructure-services.yml up -d
   ```
2. Build all modules:
   ```bash
   mvn clean install -DskipTests
   ```
3. Start `config-server` first, `discovery-server` second, then `api-gateway` and the remaining microservices.

---

## Technologies Used

- **Core:** Java 17, Spring Boot 3.0.6, Spring Cloud 2022.0.2, Spring MVC, Spring WebFlux, Spring Data JPA, Spring Data MongoDB, Spring Data Redis, Spring Security
- **Cloud & Resilience:** Spring Cloud Gateway, Spring Cloud Config, Netflix Eureka, OpenFeign, Resilience4j (`CircuitBreaker`, `Retry`, `TimeLimiter`)
- **Security:** Auth0 OAuth 2.0 / OIDC, RS256 JWT (`java-jwt`, `jwks-rsa`)
- **Databases, Cache & Messaging:** MongoDB 6, PostgreSQL 15, MySQL 8, Redis 7, Apache Kafka 7.4 (KRaft)
- **Observability:** Micrometer, Brave, Zipkin, Prometheus, Grafana
- **DevOps & Testing:** Docker, Docker Compose, Google Jib, Maven, JUnit 5, Mockito, Testcontainers, Postman

---

## API Documentation

Generate aggregated Javadoc across all modules:
```bash
mvn javadoc:aggregate
```
Pre-generated documentation is also available in [./docs/javadoc](./docs/javadoc).

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/readme-assets/api-documentation-dark.png">
  <img src="./docs/readme-assets/api-documentation.png" alt="API Documentation">
</picture>

---

## Testing

### Automated Testing
Run unit tests (no Docker needed):
```bash
mvn test -Dgroups="!integration"
```
Run full test suite (requires Docker for Testcontainers):
```bash
mvn test
```

### Manual Testing with Postman
1. Import [./postman/postman-collection.json](./postman/postman-collection.json) and [./postman/postman-environment.json](./postman/postman-environment.json).
2. Select the **Distributed Digital Banking Platform** environment.
3. Execute **Authorization** first to fetch an OAuth2 JWT token (`{{access_token}}`), then run any endpoint under `Test connection` or `Test function`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/readme-assets/manual-testing-with-postman-dark.png">
  <img src="./docs/readme-assets/manual-testing-with-postman.png" alt="Manual Testing with Postman">
</picture>

---

## Monitoring & Observability

### Zipkin
- URL: `http://localhost:9411` — Inspect end-to-end distributed request traces across services and Kafka.

### Prometheus
- URL: `http://localhost:9090` — Scrapes `/actuator/prometheus` every 10s as configured in [prometheus-configuration.yml](./prometheus-configuration.yml).

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/readme-assets/prometheus-metrics-dark.png">
  <img src="./docs/readme-assets/prometheus-metrics.png" alt="Prometheus Metrics">
</picture>

### Grafana
- URL: `http://localhost:3000` (credentials: `admin` / `password`).
- Add Prometheus data source `http://prometheus:9090` and import JVM/Micrometer dashboard ID `11378`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/readme-assets/grafana-dashboard-dark.png">
  <img src="./docs/readme-assets/grafana-dashboard.png" alt="Grafana Dashboard">
</picture>

---

## License

This project is licensed under the [MIT License](./LICENSE). Based on the open-source architecture by `zoltanvin`, refactored and enhanced by **Omkar** (`com.banking.platform`).
