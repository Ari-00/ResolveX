# INTERVIEW PREPARATION

### 1. Why Java 21?

App targets Java 21 bytecode and uses records and List.getFirst. Local verification ran on JDK 23.

### 2. What is a record here?

Rules.Candidate groups the immutable inputs to scoring with a score method.

### 3. Where is encapsulation useful?

Catalog hides Redis serialization and fallback from Desk.me.

### 4. Which dependencies are injected?

Automation receives JdbcTemplate and Clock through its constructor.

### 5. How does startup work?

App enables scheduling, creates security beans and runs a dev-only seed after migration.

### 6. Why a monolith?

Desk can change a ticket and write history in one database transaction.

### 7. What is a DTO?

Desk.Draft accepts only employee-editable creation fields.

### 8. How are inputs validated?

Jakarta constraints reject blank titles and out-of-range urgency before Desk.create.

### 9. Why use versioned routes?

The /api/v1 prefix leaves room for incompatible future representations.

### 10. Where does the SPA hold credentials?

main.tsx keeps bearer authorization in an Axios instance. Refresh cookies are HttpOnly.

### 11. How are passwords stored?

App supplies a BCrypt encoder and Auth compares the submitted password against the hash.

### 12. Why store token digests?

A database read alone should not yield reusable refresh values.

### 13. How is refresh single use?

Auth.consume deletes the matching unexpired digest with RETURNING inside a transaction.

### 14. How does a role change affect sessions?

Desk.manage increments epoch and deletes stored tokens. Desk.user checks epoch on every request.

### 15. What is the CSRF defense?

Auth demands X-Resolve, a non-simple header. The service uses same-origin requests and strict cookies.

### 16. How is object access checked?

Desk.ticket adds User.scope to the ID predicate so another employee sees a missing resource.

### 17. Where are internal notes hidden?

Desk.detail filters private history in SQL before serialization.

### 18. How do uploads work?

Desk.upload checks leading bytes, assigns a UUID and stores bytes in PostgreSQL.

### 19. Why separate number and ID?

The UUID supports links. The sequence supplies readable reference numbers without counting rows.

### 20. Can numbers skip?

PostgreSQL sequences can advance on rolled-back or conflicting inserts. Gaps are acceptable.

### 21. How does normalization help?

A ticket references one policy and one category. Shared labels and targets live in separate tables.

### 22. What does ACID protect?

The create transaction commits the ticket and its history together or rolls back both.

### 23. How does optimistic locking work?

Desk.change increments only when the supplied version matches. Zero affected rows means conflict.

### 24. What does the concurrent test prove?

verify.py sends two acceptances using one version and expects 200 and 409.

### 25. Why an advisory lock?

Automation.lock serializes capacity within a department and grouping within a category across instances.

### 26. What is the lock trade-off?

Different departments sharing a category can still wait on correlation. Keep the lock order consistent to avoid deadlocks.

### 27. How do retries avoid duplicate tickets?

Creator plus Idempotency-Key identifies a request. Clients must reuse that key on retry.

### 28. How are invalid transitions handled?

Rules.next lists allowed edges. Desk rejects unlisted moves and requires resolution text.

### 29. What happens after reopening?

Desk.change clears resolution details and gives a new SLA cycle within seven days.

### 30. How is priority calculated?

Rules.priority indexes a three-by-three impact and urgency matrix.

### 31. How are engineers ranked?

Rules.Candidate combines skill, capacity, availability and prior SLA compliance.

### 32. What if history is missing?

The historical component uses 0.5, worth five points.

### 33. How are ties resolved?

Rules.choose prefers lower load and then lexical email.

### 34. What if everyone is busy?

The ticket remains OPEN. A private routing event explains why.

### 35. How is SLA progress measured?

Automation.scan compares the clock with start plus a fraction of the allotted period.

### 36. What prevents repeated warnings?

The database key combines ticket, cycle start and level. Only inserted events generate alerts.

### 37. Why inject Clock?

Tests can supply a fixed instant to the scheduler without changing the host clock.

### 38. How does correlation work?

Rules.words creates token sets. Rules.similarity divides shared token count by the geometric mean of sizes.

### 39. Why count distinct reporters?

Repeated submissions by one account cannot meet the five-person threshold.

### 40. What is a false negative here?

A related VPN title can lack any matching token. RulesTest.evaluate includes a synonym example.

### 41. How are incidents resolved?

Desk.manage locks the incident, verifies its state and updates active linked tickets with individual history.

### 42. Which reads use Redis?

Catalog caches authenticated lookup lists. Analytics caches administrator aggregates by account, dates and a revision key.

### 43. How does invalidation work?

Catalog.invalidate schedules deletion after transaction commit. TTL bounds stale entries on failure.

### 44. Why an outbox?

The V2 trigger writes the notification ID inside the same transaction as the notice.

### 45. How is redelivery handled?

Delivery.deliver conditionally marks the row consumed and skips an already committed ID.

### 46. Can email be duplicated?

Yes. SMTP may succeed just before rollback. A provider supporting idempotency keys would help.

### 47. How did you evaluate the index?

index.sql uses identical queries, a warm-up and three measured executions per variant on one temporary table.

### 48. What does p95 mean?

About 95 percent of sampled HTTP durations are at or below that value. It does not measure background delivery.

### 49. How do you deploy locally?

Compose starts PostgreSQL and Mailpit by default. App and extras profiles add containers when needed.

### 50. What would you change next?

Finish separating Desk persistence and test broker crashes and high-contention writes on dedicated equipment.


## Revision 4

Why can one notice arrive twice? The SMTP server can accept the message before the database commits. A retry can send the same notice again. Why is there a snapshot on bulk resolution? It protects the reviewed set if another report arrives before confirmation.
