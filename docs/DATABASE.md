# DATABASE

```mermaid
erDiagram
 users ||--o{ tickets : creates
 departments ||--o{ users : scopes
 categories ||--o{ tickets : classifies
 tickets ||--o{ history : records
 tickets ||--o{ attachments : stores
 tickets ||--o| feedback : receives
 incidents o|--o{ tickets : groups
 policies ||--o{ tickets : targets
 tickets ||--o{ sla_events : deduplicates
 users ||--o{ tokens : authenticates
 notifications ||--o| outbox_events : schedules
```

|Relation|Meaning and constraints|
|---|---|
|tickets|UUID identifies the record. A sequence allocates the unique display number. Creator plus request UUID deduplicates submissions. Version protects edits. Creator and engineer indexes support ordered queues.|
|users|Email primary key, role check, BCrypt hash, epoch for session invalidation. One department and skill per user.|
|history|Ticket and sequence index orders comments, routing reasons and state events. Private rows are filtered in SQL.|
|policies and sla_events|Minutes range from 1 to 43200. Ticket, cycle start and threshold form the event key.|
|incidents|A ticket points to one incident. Severity and owner describe the group.|
|notifications and outbox_events|Shared ID connects the user notice to publisher attempts, sent and consumed times.|
|tokens|SHA-256 digest key plus kind and expiry. Login and reset material never appears in the UI response together.|
|attachments|UUID key, inferred extension and private bytes.|
|audit|Actor, action, time. Only admin API reads the newest 200.|

Run benchmarks/scripts/index.sql with psql. The transaction rolls back a temporary 100k-row relation. Inspect benchmarks/raw-results/index.txt for sequential scans and index plans.

V3 adds a singleton routing_config row with a version managed by JPA and a database check on total weights. Engineer_skills links email and additional category with a composite primary key. Preferences tracks theme, display name and mail opt-in. Incident_history retains decisions across rejection and resolution. The migration also adds indexes on notification recipients, open assignments, incident links and recent failed authentication attempts.


## Revision 4

Flyway V4 adds failed_at, failure_stage and replay_count to outbox_events. An index selects unresolved failures and another supports open offers by department and priority. Existing exhausted unsent events are marked failed. Use a backup and test upgrades on a copy. See diagrams/flows.md.

## V5 delivery migration

The new sending_at timestamp marks intent before external SMTP. delivery_attempts increments when the listener acquires an event, including suppressed emails. A partial index covers interrupted delivery and another supports unresolved category lookups. Ordinary publish failures retain their existing retry markers. Pending mail after a crash becomes eligible for operator review after five minutes. Keep a database backup before migrating. Do not roll back to an older consumer while uncertain intents exist.
