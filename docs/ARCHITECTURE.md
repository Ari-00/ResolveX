# ARCHITECTURE

ResolveX is a single Spring Boot service behind a same-origin React client. App configures token verification, Auth issues sessions, Desk coordinates API workflows, Access handles account and ownership checks, Analytics owns the dashboard queries, RoutingService updates a versioned JPA entity and LiveUpdates signals authorized sessions after commit, Rules contains pure decisions, Automation runs SQL-backed routing and scheduling, Catalog owns shared lookup data and Delivery publishes notices. The controller still contains persistence code. Separate domain repositories are future work.

```mermaid
flowchart LR
 Browser --> ViteOrNginx --> Spring
 Spring --> PostgreSQL
 Spring --> Redis
 PostgreSQL --> Outbox --> RabbitMQ --> Worker --> Mailpit
```
See [flow diagrams](diagrams/flows.md).


## Revision 4

ClaimService checks eligibility in the transaction. QueueRepository isolates queue SQL. IncidentReview calculates a snapshot before a bulk write. Reports creates scoped exports and DeliveryRecovery handles replay. Desk still coordinates multiple resource types. Operations and Queues separate UI actions from the main shell. See [flows](diagrams/flows.md).


## Revision 5

See [ticket and delivery boundaries](ResolveX-Revision-5-Architecture-Report.md). TicketService owns creation and lifecycle mutations.
