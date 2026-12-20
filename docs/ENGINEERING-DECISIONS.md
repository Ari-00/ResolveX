# ENGINEERING DECISIONS

Read [ADR 001](decisions/001-storage.md) and [ADR 002](decisions/002-events.md). A transaction locks the department for capacity and then the category for correlation. Incident decisions use the same category namespace. This keeps multi-department correlation consistent while allowing unrelated departments and categories to progress. High-volume categories can still contend.


## Revision 4

Correlation stays synchronous so linking and decision checks share transaction ordering. Snapshot checks prevent resolving different membership from what the administrator reviewed. Delivery uses durable publication and a manual recovery path. An SMTP server cannot participate in the PostgreSQL commit. A provider with an idempotency key would reduce duplication.
