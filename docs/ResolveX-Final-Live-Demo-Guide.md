# ResolveX — Recruiter Live Demonstration Guide (English & Hinglish)

## 30-Second Introduction
- **English:** "ResolveX is a full-stack IT service desk built with Spring Boot 3.5, PostgreSQL, and React 19. It features automated weighted ticket routing, SLA escalation tracking, English/Hinglish incident correlation, transactional outbox notifications, and a real isolated live demo where you can switch between Employee, Engineer, and Admin roles with zero registration."
- **Hinglish:** "ResolveX ek full-stack IT service desk hai jo Spring Boot 3.5, PostgreSQL aur React 19 par bana hai. Isme weighted auto-routing, SLA tracking, Hinglish/English incident detection, RabbitMQ outbox notifications aur ek isolated live demo hai jahan aap bina signup kiye Employee, Engineer aur Admin roles switch karke real backend test kar sakte ho."

## 5-Minute Live Walkthrough
1. **Enter Demo as Employee** (`Continue as Employee`) — explain: *"Each click provisions a unique 30-minute UUID workspace inside isolated `demo_*` PostgreSQL tables, never touching real users."*
2. **Create a Ticket** (`New Ticket`) — enter title `"East wing wifi dropping"`, category `Network`, impact `1`, urgency `1`. Observe auto-assigned engineer and P1 SLA deadline computed by `Rules.choose()` and `policies`.
3. **Switch to Engineer** (`ENGINEER` button in top bar) — open that ticket, post a **private internal note** and click `IN_PROGRESS` → `RESOLVED`. Explain optimistic locking (`version`) and why internal notes are hidden from Employees.
4. **Switch back to Employee** (`EMPLOYEE`) — open the same ticket, verify the internal note is **hidden**, verify the resolution, and click `Rate 5 ★`.
5. **Switch to Admin** (`ADMIN`) — open **Incidents** to confirm/bulk-resolve the suspected East Wing Wi-Fi cluster, and open **Analytics** to show live SQL aggregations.
6. **Reset Demo** — explain automatic 30-minute cleanup (`@Scheduled cleanupExpired`) and `ON DELETE CASCADE`.

## Cold-Start Tip (Free-Tier Hosting)
- Free-tier web services (e.g., Render) sleep after 15 minutes idle and take 30–60 seconds on the first request. Mention it openly while showing the architecture diagram, or keep the fallback browser demo (`https://resolvex-ari-demo.meshedseal128.chatgpt.site`) open in a second tab.

## Key Engineering Concepts to Highlight in Interviews
1. **Why Modular Monolith?** Clean `Controller → Service → Repository → PostgreSQL` layers (`Desk` → `TicketService`, `AdminService`, `AttachmentService`, `QueueRepository`) without unnecessary microservice overhead.
2. **Why Decouple Broker Confirms from DB Transactions?** Holding `@Transactional` row locks across RabbitMQ publisher confirms starved HikariCP (8 slots) at 50 VUs. Revision 5.1 claims rows with a short lease (`SKIP LOCKED`), releases the connection during broker confirms, and batch-updates outcomes.
3. **How Is Demo Isolation Enforced?** Server-side signed JWT claim (`demo: true`, `ws: <uuid>`). Every `/api/v1/demo/**` query filters by `workspace_id` from the JWT, and `Access.current()` explicitly rejects demo JWTs from real endpoints (`403`).
4. **Why Rule-Based Incident Detection?** Zero GPU, zero paid API cost, explainable scoring, and mandatory human admin review before bulk resolution.
