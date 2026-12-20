# Day 12 | Messaging

Courier handoff se pehle register mein sending mark hota hai. Receipt unclear ho toh operator verify karta hai.

## Follow the request

Outbox → RabbitMQ → mail intent → SMTP → acknowledgment

Redis catalog speed badhata hai. WebSocket refresh signal deta hai. RabbitMQ background delivery handle karta hai.

Open [backend/src/main/java/rx/Delivery.java](../../backend/src/main/java/rx/Delivery.java#L121) and find `public void deliver`. Read the following section with its caller.

## Alternative

Inline email makes a request depend on SMTP latency.

## Common mistake

Queue depth zero ka matlab outbox empty nahi hai.

## Exercise

production.py ka deferred failure aur acknowledgment read karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Why an outbox?

- Why broker confirms?

- Why UNCERTAIN?

- Can replay duplicate?

- Why Redis fallback?

## Answer key

### 56. Why an outbox?

Ticket transaction ke saath durable notification record.

### 57. Why broker confirms?

Publication acceptance verify karne ke liye.

### 58. Why UNCERTAIN?

SMTP accept aur DB commit ke beech failure possible hai.

### 59. Can replay duplicate?

Haan, incorrect manual verification se.

### 60. Why Redis fallback?

Cache down ho tab bhi database authoritative hai.

## Revision

Redis catalog speed badhata hai. WebSocket refresh signal deta hai. RabbitMQ background delivery handle karta hai. Queue depth zero ka matlab outbox empty nahi hai.
