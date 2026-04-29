# 💳 Distributed Payment Processing System

![Java](https://img.shields.io/badge/Java-17-orange?logo=java)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen?logo=springboot)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-Event%20Streaming-black?logo=apachekafka)
![Redis](https://img.shields.io/badge/Redis-Caching-red?logo=redis)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Containerized-blue?logo=docker)

A production-grade microservices-based payment processing backend built with Spring Boot, Apache Kafka, Redis, and PostgreSQL. Designed to simulate real-world fintech infrastructure with idempotent transactions, fraud detection, JWT-secured APIs, and event-driven notifications.

---

## 🏗️ Architecture

```
Client Request
     │
     ▼
[JWT Auth Filter] ──► [Spring Security RBAC]
     │
     ▼
[Payment Controller]
     │
     ├──► [Fraud Check Service]  ← Rule-based detection (amount, daily limit, self-transfer)
     │
     ├──► [Payment Service]  ← Idempotency check → Balance debit/credit → Audit log
     │         │
     │         ├──► [PostgreSQL]  ← Transaction records + Wallet state (Optimistic Locking)
     │         │
     │         └──► [Redis Cache]  ← Wallet balance caching (TTL: 10 min)
     │
     └──► [Kafka Producer]  ── payment-events ──► [Notification Consumer]
                            ── notification-events ──► [Audit Consumer]
```

---

## ✨ Features

| Feature | Detail |
|---|---|
| **Idempotent Payments** | Duplicate requests return the same response — no double charges |
| **Optimistic Locking** | `@Version` on Wallet entity prevents concurrent balance corruption |
| **Fraud Detection** | Rule-based checks: single-txn limit (₹1L), daily limit (₹5L), self-transfer |
| **Redis Caching** | Wallet balance cached with 10-min TTL, evicted on updates |
| **Kafka Events** | Payment events streamed to `payment-events` and `notification-events` topics |
| **JWT + RBAC** | Stateless auth with USER and ADMIN roles, fine-grained endpoint control |
| **Swagger UI** | Full API documentation at `/swagger-ui.html` |
| **Global Exception Handling** | Consistent error responses across all endpoints |
| **Docker Ready** | Full stack with `docker-compose up` |

---

## 🛠️ Tech Stack

- **Java 17** + **Spring Boot 3.2**
- **Spring Security** — JWT stateless auth, RBAC with `@PreAuthorize`
- **Spring Data JPA / Hibernate** — ORM with optimistic locking
- **Apache Kafka** — Async event streaming for payments and notifications
- **Redis** — Distributed caching of wallet balances
- **PostgreSQL** — Primary datastore with custom indexes for query optimization
- **Docker & Docker Compose** — Full containerized local setup
- **Swagger / OpenAPI 3** — Auto-generated API docs

---

## 🚀 Getting Started

### Prerequisites
- Docker + Docker Compose installed
- Java 17+ (for local development)
- Maven 3.8+

### Run with Docker (Recommended)

```bash
# Clone the repository
git clone https://github.com/PRIYANSH-TOMAR/payment-processing-system.git
cd payment-processing-system

# Start all services (PostgreSQL, Redis, Kafka, App)
docker-compose up --build

# App runs at: http://localhost:8080
# Swagger UI:  http://localhost:8080/swagger-ui.html
```

### Run Locally

```bash
# Start infrastructure only
docker-compose up postgres redis kafka -d

# Run the application
mvn spring-boot:run
```

---

## 📡 API Endpoints

### Auth
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user (auto-creates wallet) |
| POST | `/api/auth/login` | Login and receive JWT token |

### Payments (JWT Required)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/payments/transfer` | Transfer funds between wallets |
| POST | `/api/payments/wallet/credit` | Add funds to wallet |
| GET | `/api/payments/wallet/balance` | Get current balance (Redis-cached) |
| GET | `/api/payments/transactions` | Paginated transaction history |
| GET | `/api/payments/admin/all-transactions` | All transactions (ADMIN only) |

---

## 🔐 Authentication Flow

```
1. POST /api/auth/register  →  Returns JWT token
2. Use token in all requests:
   Header: Authorization: Bearer <token>
```

---

## 💡 Key Design Decisions

**1. Idempotency Key** — Every transfer requires a unique client-generated key. Duplicate requests with the same key return the existing transaction instead of processing again.

**2. Optimistic Locking** — `@Version` field on Wallet entity ensures that if two concurrent requests try to modify the same wallet, only one succeeds. The other gets a `OptimisticLockException` and must retry.

**3. Redis Cache** — Wallet balance is cached after every fetch and evicted on any credit/debit operation. This reduces DB hits for high-frequency balance checks.

**4. Kafka for Decoupling** — Payment processing and notification dispatch are decoupled. Even if the notification service is down, events stay in Kafka and are processed when it recovers.

---

## 📊 Database Schema

```
users          → id, email, password, full_name, role, created_at
wallets        → id, user_id, balance, daily_spent, version (optimistic lock), created_at
transactions   → id, idempotency_key, sender_wallet_id, receiver_wallet_id,
                  amount, description, status, type, failure_reason, created_at, processed_at
```

**Indexes:** `idx_txn_idempotency` (unique), `idx_txn_sender`, `idx_txn_receiver`, `idx_txn_status`, `idx_txn_created_at`

---

## 🧪 Running Tests

```bash
mvn test
```

---

## 📁 Project Structure

```
src/main/java/com/priyansh/payment/
├── config/          # SecurityConfig, RedisConfig, KafkaConfig
├── controller/      # AuthController, PaymentController
├── dto/             # Request/Response DTOs with validation
├── entity/          # User, Wallet, Transaction (JPA entities)
├── exception/       # GlobalExceptionHandler, PaymentException
├── filter/          # JwtAuthFilter (OncePerRequestFilter)
├── kafka/           # PaymentEvent, PaymentEventProducer, NotificationConsumer
├── repository/      # JPA repositories with custom @Query
├── service/         # AuthService, PaymentService, FraudCheckService
└── util/            # JwtUtil
```

---

## 🙋 Author

**Priyansh Tomar**
- LinkedIn: [linkedin.com/in/priyansh-tomar](https://linkedin.com/in/priyansh-tomar-753430201)
- GitHub: [github.com/PRIYANSH-TOMAR](https://github.com/PRIYANSH-TOMAR)
