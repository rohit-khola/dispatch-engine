# Tomato — Dispatch Engine

A Java/Spring Boot backend for food delivery, designed to assign nearby available riders asynchronously and provide live order tracking. The design target is 50,000 orders per day; this throughput has not been benchmarked.

## Features

- JWT authentication and role-based authorization
- Idempotent order creation and controlled order state transitions
- Signed, idempotent payment webhooks
- Redis GEO rider discovery and heartbeat-based online status
- RabbitMQ dispatch with transactional outbox
- Capacity-aware rider offers, acceptance and expiration
- Server-Sent Events (SSE) tracking and approximate ETA
- AI support using authorized backend order data
- Evaluation actor provisioning and Swagger UI

## Technology stack

Java 21, Spring Boot, Spring Security, PostgreSQL, Flyway, Redis, RabbitMQ, Maven, Docker and OpenAI API.

## Local setup

Clone the repository:

```bash
git clone https://github.com/rohit-khola/dispatch-engine.git
cd dispatch-engine/dispatch-engine
```

Start infrastructure (Docker required):

```bash
docker run -d --name tomato-postgres -e POSTGRES_DB=tomato_db -e POSTGRES_USER=tomato -e POSTGRES_PASSWORD=tomato123 -p 127.0.0.1:5433:5432 postgres:17
docker run -d --name tomato-redis -p 127.0.0.1:6379:6379 redis:7.4-alpine
docker run -d --name tomato-rabbitmq -e RABBITMQ_DEFAULT_USER=tomato -e RABBITMQ_DEFAULT_PASS=tomato123 -p 127.0.0.1:5672:5672 -p 127.0.0.1:15672:15672 rabbitmq:4-management
```

These credentials are local development examples only. Reuse existing containers if already created.

Set environment variables in IntelliJ Run Configuration or PowerShell:

```powershell
$env:DB_USERNAME='tomato'
$env:DB_PASSWORD='tomato123'
$env:RABBITMQ_USERNAME='tomato'
$env:RABBITMQ_PASSWORD='tomato123'
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($key)
$env:JWT_SECRET=[Convert]::ToBase64String($key)
$rng.Dispose()
$env:PAYMENT_WEBHOOK_SECRET='whsec_aiopen_r2_test'
$env:EVAL_ENABLED='true'
$env:OPENAI_API_KEY='your-api-key'
```

Use the example webhook secret and evaluation mode only in an isolated evaluation environment. Never commit real secrets. The current committed YAML requires OPENAI_API_KEY; changing its placeholder to `${OPENAI_API_KEY:}` makes it optional for startup, but AI support still requires a valid key.

```powershell
.\mvnw.cmd spring-boot:run
```

Flyway initializes the database automatically. On Linux/macOS use `./mvnw spring-boot:run` with equivalent exported environment variables.

- Health: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/docs
- RabbitMQ management: http://localhost:15672

## API reference

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| GET | /api/users/me | Authenticated |
| POST | /api/eval/actors | Evaluation mode only |
| POST | /api/orders | Customer |
| GET | /api/orders/{id} | Authorized owner/admin |
| POST | /api/orders/{id}/status | Authorized actor |
| POST | /api/payments/webhook | Signed webhook |
| POST | /api/riders/{id}/location | Rider |
| GET | /api/riders/{id}/offers | Rider |
| POST | /api/riders/{id}/offers/{offerId}/accept | Rider |
| GET | /api/orders/{id}/track | Customer owner/admin |
| POST | /api/support/ask | Customer owner/admin |

Use `Authorization: Bearer <token>` for protected endpoints. Order creation requires an `Idempotency-Key` header.

### Evaluation flow

Provision actors using `POST /api/eval/actors`:

```json
{"riders":2,"restaurants":1,"customers":1,"near":{"lat":30.7333,"lng":76.7794},"rider_capacity":2}
```

Use returned IDs and tokens for subsequent requests. Create an order with the customer token and a unique idempotency key:

```json
{"restaurant_id":"<restaurant-id>","items":[{"name":"Pizza","quantity":2,"unit_price":200}],"delivery_location":{"latitude":30.74,"longitude":76.78}}
```

Check Swagger for exact request fields. Send a signed payment event with the matching total, then move the order to ACCEPTED and READY using the restaurant token. Send rider location pings (`{"lat":30.7333,"lng":76.7794}`), poll offers, accept a valid offer, and move the order to PICKED_UP and DELIVERED using the assigned rider token. Subscribe to tracking with the customer token and `Accept: text/event-stream`.

Payment signature: `X-Signature: t=<unix-seconds>,v1=<hex-hmac>` where the HMAC-SHA256 input is `<timestamp>.<raw request body>` and the key is the configured webhook secret. Payment event example:

```json
{"id":"payment-001","type":"payment.succeeded","data":{"order_id":"<order-id>","amount":400}}
```

AI support request:

```json
{"order_id":"<order-id>","question":"Where is my order?"}
```

## Build and deployment

```powershell
.\mvnw.cmd clean package -DskipTests
```

The repository currently contains `dockerFile`; build explicitly with `docker build -f dockerFile -t tomato-dispatch .` or rename it to `Dockerfile`. For a container deployment, override `SPRING_DATASOURCE_URL`, `SPRING_DATA_REDIS_HOST`, `SPRING_RABBITMQ_HOST` and other connection properties to point to reachable services rather than localhost. Supply secrets through the hosting environment. Disable evaluation mode outside isolated testing.

## Verification and limitations

The source includes the major modules. Full concurrency tests, load benchmarks, live AI integration and public deployment are not established by this documentation. ETA uses a distance-based estimate, not live traffic. SSE uses periodic polling. No frontend is required. See [ARCHITECTURE.md](ARCHITECTURE.md) for design details.
