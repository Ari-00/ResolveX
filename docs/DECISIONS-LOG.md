# ResolveX Revision 5.1 — Decisions Log

- **2026-12-20 (Recovery):** Remote GitHub `main` only contained Revision 4 (`fb1c39b`). Verified uploaded `ResolveX-Revision-5.zip` (SHA256 `24ea37fc...`, 296 files, CRC clean, no `.env`). Created branch `revision-5.1` from `main` and committed exact R5 baseline (`aa76ab1`) so R4 history remains intact.
- **2026-12-20 (Environment):** Running in remote Linux VM (4 vCPU, 15 GB RAM, 85 GB disk). Windows-only Word COM (`render.ps1`) and Windows Defender scanner checks cannot execute here; Linux-compatible reporting & testing will be used.
- **2026-12-20 (Delivery.java):** Decouple RabbitMQ `correlation.getFuture().get()` from PostgreSQL `@Transactional` row locks so publisher confirms do not starve HikariCP connections under load.
- **2026-12-20 (Automation.java):** Avoid redundant `push()` UNION queries inside `route()` and `TicketService.change()`, and replace full historical `tickets` join in `route()` with targeted open-load + resolved-performance subqueries.
- **2026-12-20 (Demo Isolation):** Implement temporary scoped demo workspaces using a `workspace_id` / `demo_session` model with automatic expiration (30 min), role switching strictly within that workspace, disabled outbound SMTP, and bounded record creation — no separate JVM per visitor.
