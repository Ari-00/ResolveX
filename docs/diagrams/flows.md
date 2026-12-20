# ResolveX flows
## Authentication
```mermaid
sequenceDiagram
 Browser->>Auth: Sign in
 Auth->>PostgreSQL: Load password hash
 Auth-->>Browser: JWT and scoped cookie
 Browser->>Auth: Refresh with custom header
 Auth->>PostgreSQL: Consume previous digest and insert new digest
 Auth-->>Browser: New JWT and cookie
```
## Lifecycle
```mermaid
stateDiagram-v2
 OPEN --> ASSIGNED
 ASSIGNED --> IN_PROGRESS
 IN_PROGRESS --> PENDING_USER
 PENDING_USER --> IN_PROGRESS
 IN_PROGRESS --> RESOLVED
 RESOLVED --> REOPENED
 REOPENED --> IN_PROGRESS
 RESOLVED --> CLOSED
```
## Assignment
```mermaid
flowchart LR
 Lock --> Department --> Available --> Capacity --> Score --> TieBreak --> History
 Capacity -->|none| Open
```
## SLA
```mermaid
flowchart LR
 Scan --> Threshold --> UniqueInsert --> History --> Engineer
 History -->|90 or 100| Admin
```
## Correlation
```mermaid
flowchart LR
 Title --> Tokens --> Cosine --> Reporters --> Suspected --> Confirmed --> Resolution
 Suspected --> Rejected
```
## Event delivery
```mermaid
flowchart LR
 Notification --> Trigger --> Outbox --> Publisher --> RabbitMQ --> Consumer --> Mailpit
 Consumer -->|exhausted| DeadLetter
```

## Revision 4

```mermaid
flowchart LR
  Engineer --> Offers --> ClaimService --> PostgreSQL
  Admin --> IncidentReview --> PostgreSQL
  Admin --> DeliveryRecovery --> PostgreSQL
  PostgreSQL --> Publisher --> RabbitMQ --> Consumer --> SMTP
  Consumer -->|exhausted| Quarantine --> PostgreSQL
```

```mermaid
erDiagram
  USERS ||--o{ TICKETS : creates
  USERS o|--o{ TICKETS : owns
  INCIDENTS o|--o{ TICKETS : groups
  TICKETS ||--o{ HISTORY : retains
  NOTIFICATIONS ||--|| OUTBOX_EVENTS : triggers
  OUTBOX_EVENTS {
    bigint id PK
    timestamptz failed_at
    varchar failure_stage
    int replay_count
  }
```
