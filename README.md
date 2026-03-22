# Payment Platform

A multi-service payment platform demonstrating distributed systems design, event-driven architecture, and financial-grade engineering practices. Built with Spring Boot 3, Kafka, PostgreSQL, and Redis.

## Architecture

```
Client --> API Gateway (9090) --> Account Service (9091)
                              --> Transaction Service (9082)
                              --> Payment Service (8083)

Kafka Event Bus:
  txn.created     --> Payment Service, Fraud Detection
  txn.settled     --> Transaction Service, Reconciliation, Notification
  fraud.alert     --> Transaction Service
  txn.compensation.required --> Transaction Service
  notif.send      --> Notification Consumer
```

### Services

| Service | Container | Host Port | Description |
|---------|-----------|-----------|-------------|
| **API Gateway** | pp-api-gateway | 9090 | JWT auth, rate limiting (Redis), correlation IDs, request routing |
| **Account Service** | pp-account-service | 9091 | Account CRUD, balance management with optimistic locking, Redis cache |
| **Transaction Service** | pp-transaction-service | 9082 | Transfer orchestration, idempotency (SHA-256), Kafka producer |
| **Payment Service** | pp-payment-service | 8083 | Consumes `txn.created`, credits target account, publishes `txn.settled` |
| **Notification Service** | pp-notification-service | 8084 | Consumes settlement events, dispatches notification events |
| **Fraud Detection** | pp-fraud-detection-consumer | 8085 | Rule engine (velocity, amount threshold), shadow mode, publishes `fraud.alert` |
| **Reconciliation** | pp-reconciliation-consumer | 8086 | Scheduled batch reconciliation, balance verification, S3 report upload |

### Infrastructure

| Component | Container | Host Port |
|-----------|-----------|-----------|
| PostgreSQL (Account DB) | pp-postgres-account | 5434 |
| PostgreSQL (Transaction DB) | pp-postgres-transaction | 5433 |
| Redis | pp-redis | 6379 |
| Kafka | pp-kafka | 9092 (external), 29092 (internal) |
| Zookeeper | pp-zookeeper | 2181 |
| LocalStack (S3, DynamoDB) | pp-localstack | 4566 |

## Prerequisites

- Java 17+
- Maven 3.8+
- Docker & Docker Compose

## Quick Start

### 1. Start Infrastructure

```bash
docker-compose up -d postgres-account postgres-transaction redis zookeeper kafka localstack
```

### 2. Build All Services

```bash
mvn clean package -DskipTests
```

### 3. Run Services

Start each service individually (in separate terminals):

```bash
cd account-service && mvn spring-boot:run
cd transaction-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
cd fraud-detection-consumer && mvn spring-boot:run
cd reconciliation-consumer && mvn spring-boot:run
cd api-gateway && mvn spring-boot:run
```

Or run everything via Docker Compose:

```bash
mvn clean package -DskipTests
docker-compose up --build
```

## API Usage

### Create Account

```bash
curl -X POST http://localhost:9090/accounts \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <jwt-token>" \
  -d '{
    "ownerId": "550e8400-e29b-41d4-a716-446655440000",
    "ownerName": "John Doe",
    "currency": "USD"
  }'
```

### Check Balance

```bash
curl http://localhost:9090/accounts/{id}/balance \
  -H "Authorization: Bearer <jwt-token>"
```

### Initiate Transfer

```bash
curl -X POST http://localhost:9090/transactions/transfer \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <jwt-token>" \
  -d '{
    "sourceAccountId": "<source-uuid>",
    "targetAccountId": "<target-uuid>",
    "amount": 100.00,
    "currency": "USD",
    "clientRef": "transfer-001"
  }'
```

### Get Transaction

```bash
curl http://localhost:9090/transactions/{id} \
  -H "Authorization: Bearer <jwt-token>"
```

## Transaction Flow

```
1. Client sends transfer request to API Gateway
2. Gateway validates JWT, injects correlation ID, routes to Transaction Service
3. Transaction Service checks idempotency (Redis + DB)
4. Transaction Service debits source account (sync REST call with circuit breaker)
5. Transaction persisted as PENDING, txn.created event published to Kafka
6. Payment Service consumes event, credits target account
7. Payment Service publishes txn.settled event
8. Transaction Service updates status to SETTLED
9. If credit fails after 3 retries: DLQ -> compensation event -> source account refunded
```

## Key Design Decisions

| Decision | Choice | Why |
|----------|--------|-----|
| Inter-service comms | Kafka (async) + REST (sync) | Decouples services; sync only where immediate response needed |
| Idempotency | SHA-256 in Redis (24h TTL) | Sub-ms duplicate detection; prevents double-debits |
| Fraud checks | Async, parallel to credit | Fraud latency must not impact transaction P99 |
| Compensation over 2PC | Choreography saga | 2PC too slow/brittle for payments; eventual consistency preferred |
| Balance cache | Redis, 5s TTL, write eviction | Near-real-time reads without DB pressure |

## Configuration

All services are configured via `application.yml` with environment variable overrides:

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_USERNAME` | postgres | Database username |
| `DB_PASSWORD` | postgres | Database password |
| `REDIS_HOST` | localhost | Redis hostname |
| `KAFKA_BOOTSTRAP_SERVERS` | localhost:9092 | Kafka brokers |
| `ACCOUNT_SERVICE_URL` | http://localhost:8081 | Account service base URL |
| `JWT_SECRET` | (default dev key) | JWT signing secret |

## Monitoring

All services expose:
- `GET /actuator/health` - Liveness and readiness probes
- `GET /actuator/metrics` - Micrometer metrics
- `GET /actuator/prometheus` - Prometheus-format metrics

Key metrics: TPS, Kafka consumer lag, Redis hit rate, DB connection pool utilization.

## Project Structure

```
payment-platform/
├── pom.xml                          # Parent POM
├── docker-compose.yml               # Full local environment
├── payment-platform-common/         # Shared DTOs, events, exceptions, utilities
├── api-gateway/                     # Spring Cloud Gateway + JWT + rate limiting
├── account-service/                 # Account management + balance cache
├── transaction-service/             # Transfer orchestration + idempotency
├── payment-service/                 # Credit processing + settlement
├── notification-service/            # Notification dispatch
├── fraud-detection-consumer/        # Rule engine + velocity checks
└── reconciliation-consumer/         # Batch reconciliation + S3 reports
```

## Documentation

- [Payment_Platform_HLD_v2.docx](Payment_Platform_HLD_v2.docx) - High Level Design
- [Payment_Platform_LLD.docx](Payment_Platform_LLD.docx) - Low Level Design
