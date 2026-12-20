# ResolveX Revision 5.1 — Bug Tracker

| ID | Severity | Location | Description | Status |
|---|---|---|---|---|
| BUG-01 | HIGH | `Delivery.java:62-103` | `@Transactional` holds DB connection & row locks while waiting synchronously on RabbitMQ publisher confirms (up to 3s × 32 msgs) | FIXING |
| BUG-02 | HIGH | `Automation.java:77-137` | `route()` joins all historical tickets and calls `history()` (which runs `push()` UNION query) 3× per ticket create | FIXING |
| BUG-03 | MEDIUM | `TicketService.java:150-158` | `priority` SQL `UPDATE` runs before validating `c.value.matches("[1-4]")` | FIXING |
| BUG-04 | MEDIUM | `TicketService.java:91-95` | `access.ticket(u, id)` queried twice on `assign` / `REOPENED` | FIXING |
| BUG-05 | MEDIUM | `TicketService.java:211-214` | Duplicate `bot.history()` calls emit duplicate `push()` UNION queries on state transitions | FIXING |
| BUG-06 | LOW | `Desk.java:1-476` | Controller still contains direct SQL for resources, attachments, team & incidents | PLANNED |
| BUG-07 | LOW | `frontend/main.tsx` | Single 1249-line file; needs modular extraction & ErrorBoundary | PLANNED |
