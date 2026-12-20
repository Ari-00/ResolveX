# ResolveX R5 architecture review

## Request boundaries

A React form holds a draft identifier through a failed submit. Nginx forwards the JSON request in the container deployment. Spring Security authenticates it. Desk validates the DTO and obtains the current identity. TicketService handles insertion, idempotency, ownership checks, lifecycle transitions and mutations. PostgreSQL constraints and conditional version updates arbitrate conflicting writes.

```mermaid
flowchart TD
  React --> Desk
  Desk --> Access
  Desk --> TicketService
  TicketService --> Automation
  Automation --> Rules
  Desk --> QueueRepository
  TicketService --> PostgreSQL
  Automation --> PostgreSQL
  PostgreSQL --> Outbox
  Outbox --> RabbitMQ
  RabbitMQ --> Delivery
  Delivery --> SMTP
  Delivery -->|uncertain| DeliveryRecovery
  DeliveryRecovery --> PostgreSQL
  Automation -->|after commit| LiveUpdates
```

## Changes and trade-offs

- One internal history record now holds the routing candidates for each decision. This avoids a recipient query and insert per candidate. It also creates a larger record. Internal details stay behind ticket authorization.
- A category lock now starts just before correlation. The department lock still serializes capacity decisions. Concurrent cross-department reports on the same category can progress further before serialization.
- QueueRepository, TicketService and DeliveryRecovery have distinct responsibilities. Desk still coordinates attachments and resource administration. The project remains a modular monolith.
- The scheduled publisher retains confirmations and row locking. Each batch holds locks while receiving confirmations. A slow broker can delay the scheduler. No distributed exactly-once guarantee is assumed.
- A direct admin review can acknowledge external delivery. A verified missing message can be requeued. Verification depends on honest operator input.

## Debug a delayed notification

Check whether an outbox record exists. Compare sent, sending_at, consumed, failed_at and failure_stage. Then check broker readiness and pool utilization. Investigate UNCERTAIN using the stable notification number before any replay. Avoid exporting recipient data.
