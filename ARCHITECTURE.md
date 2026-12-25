# Tomato — System Architecture

## 1. Scope and design goals

Assign the nearest eligible online rider to a READY order asynchronously, prevent duplicate assignment and capacity overflow, and expose order tracking. The workload target is 50,000 orders/day, not a measured capacity guarantee.

## 2. Architecture

The application is a modular monolith with separate infrastructure services. PostgreSQL is the durable source of truth; Redis supports fast location queries; RabbitMQ decouples dispatch from HTTP requests.

```mermaid
flowchart TD
    C[Customer / Restaurant / Rider] --> API[Spring Boot REST API + JWT]
    API --> O[Order and Payment Services]
    O --> DB[(PostgreSQL)]
    API --> L[Rider Location Service]
    L --> R[(Redis GEO + Heartbeats)]
    DB --> P[Outbox Publisher]
    P --> Q[RabbitMQ]
    Q --> W[Dispatch Worker]
    W --> R
    W --> DB
    E[Expiration and Retry Schedulers] --> DB
    E --> W
    API --> T[SSE Tracking and ETA]
    T --> DB
    T --> R
    API --> S[AI Support]
    S --> T
    S --> DB
    S --> AI[OpenAI API]
```

## 3. Order lifecycle

```mermaid
stateDiagram-v2
    [*] --> PLACED
    PLACED --> ACCEPTED: Payment verified
    ACCEPTED --> READY
    READY --> PICKED_UP: Assigned rider
    PICKED_UP --> DELIVERED
    PLACED --> CANCELLED
    ACCEPTED --> CANCELLED
```

Payment status is separate from fulfillment status. Ownership and role checks restrict transitions. Customer-scoped idempotency keys and request hashes distinguish retries from conflicting requests.

## 4. Dispatch algorithm

1. Restaurant marks a paid order READY; the order and outbox event are persisted transactionally.
2. The outbox publisher sends the event to RabbitMQ and marks it published after broker confirmation.
3. A background consumer reads the order and restaurant coordinates.
4. Redis GEO returns nearby riders within a 5 km search radius in ascending distance order. A 60-second heartbeat TTL filters offline riders.
5. The reservation service locks the order, checks assignment and pending offers, and atomically reserves capacity for an eligible rider.
6. A pending offer expires after 30 seconds. Acceptance converts reserved capacity into active capacity and assigns the rider in one transaction.
7. Expiration releases reserved capacity and creates another dispatch event. A retry scheduler also revisits waiting orders. Recent offers to the same rider are temporarily excluded.
8. Delivery completion releases active capacity.

The dispatch search is greedy by distance, not a globally optimal routing algorithm. Capacity and eligibility are rechecked in the database before reservation.

## 5. Concurrency and consistency

PostgreSQL pessimistic row locks serialize competing changes to the same order. Offer acceptance and expiration acquire order then offer locks, followed by rider capacity updates. Atomic conditional SQL updates enforce capacity:

```text
active_orders >= 0
reserved_slots >= 0
active_orders + reserved_slots <= capacity
```

Partial unique indexes prevent multiple pending offers or multiple accepted offers for one order. Acceptance checks offer status, expiry and ownership; duplicate acceptance is handled idempotently. Payment event IDs and customer/idempotency-key pairs have uniqueness constraints.

The transactional outbox provides at-least-once delivery, not exactly-once delivery. Duplicate messages must be safe to process. The database remains authoritative even if Redis location data is stale. Acceptance versus expiration and concurrent reservations require dedicated race testing to verify the intended guarantees.

## 6. Data model

| Table | Responsibility |
|---|---|
| users | Identity, password hash and role |
| restaurants | Restaurant profile and coordinates |
| riders | Rider profile, capacity and counters |
| orders | Customer, restaurant, assigned rider, state and payment |
| order_items | Order line items |
| dispatch_offers | Rider offer lifecycle and expiration |
| payment_events | Payment event deduplication and audit |
| outbox_events | Durable pending dispatch events |

Foreign keys preserve relationships. Flyway manages schema creation. Indexes support order lookup, waiting dispatch, offer expiration and outbox processing.

## 7. Location and tracking

Riders send location updates periodically (target: every 5 seconds). Redis stores longitude/latitude in a GEO index and a separate heartbeat key with a 60-second TTL. Offline riders are filtered from dispatch. Old GEO members may remain after heartbeat expiration.

SSE streams order status, rider coordinates, online state and approximate ETA to authorized customers/admins. The implementation polls every five seconds and uses a five-minute emitter timeout. ETA is estimated using Haversine distance, a route-distance multiplier, assumed travel speed and pickup allowance; it does not use actual road traffic.

## 8. Security and payments

JWTs authenticate callers and carry user identity and role. BCrypt hashes passwords. Protected services check ownership as well as role. Payment webhooks verify HMAC-SHA256 over the timestamp and raw body, enforce a timestamp window, validate the amount and deduplicate event IDs. Orders cannot be accepted before payment is verified.

Evaluation actor creation is configuration-gated and should be disabled in production. Secrets belong in environment variables. Public deployment should use TLS and private infrastructure networking.

## 9. AI support

The support service verifies access to the requested order and invokes an AI model with a backend tool for actual order details. Tool results include order state, payment state, dispatch history, rider availability and ETA. The model produces a natural-language explanation grounded in these results. Operational waiting reasons do not establish that an order is overdue. A valid API key and working provider connection are required.

## 10. Trade-offs and future work

- Modular monolith reduces deployment complexity but scales modules together.
- Redis GEO enables fast nearby lookup but does not model roads or traffic.
- Polling-based SSE is simple but adds repeated database and Redis reads.
- Outbox publishing and scheduled retries need production-grade backoff, monitoring and dead-letter handling.
- Load testing should measure dispatch latency, throughput and capacity invariants under concurrent requests.
- Dedicated race tests should cover duplicate messages, simultaneous acceptance, expiration and rider capacity contention.
- Public deployment, full benchmark results and live AI behavior remain unverified here.
