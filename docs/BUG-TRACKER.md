# ResolveX Revision 5.1 — Pre-Deployment Bug Audit & Status

## Fixed in This Audit (Committed to `revision-5.1`)
| ID | Severity | File | Bug | Fix Applied |
|---|---|---|---|---|
| DEPLOY-01 | CRITICAL | `render.yaml` | `fromDatabase.property: connectionString` injects `postgres://...`, which crashes Spring Boot HikariCP (`jdbc:postgresql://...` required). Also Render free Postgres expires in 30 days. | Changed to explicit `sync: false` JDBC `DB_URL`, `DB_USER`, `DB_PASSWORD` targeting permanent free **Neon PostgreSQL**. |
| DEPLOY-02 | CRITICAL | `frontend/DemoApp.tsx` | Global `style.css` rules for `nav` (`height: 100dvh; flex-direction: column`), `header`, and `strong` stretched `DemoApp` buttons and broke layout. | Replaced conflicting elements with scoped `div`s (`role="banner"`, `role="tablist"`) and inline pill button sizing. |
| DEPLOY-03 | CRITICAL | `backend/src/main/java/rx/SpaController.java` | Direct URL navigation or browser refresh on `/tickets`, `/incidents`, `/settings` returned `404` in single-service Docker hosting. | Added `SpaController` forwarding non-API/non-actuator/extensionless routes to `forward:/index.html`. |
| DEPLOY-04 | HIGH | `application-demo.properties` | Missing `server.forward-headers-strategy=framework` caused `req.getRemoteAddr()` to see the load balancer IP behind Render/Cloudflare (all visitors sharing 1 rate-limit bucket) and obscured HTTPS scheme. | Added `server.forward-headers-strategy=framework`. |
| DEPLOY-05 | MEDIUM | `frontend/DemoApp.tsx` | `axios.create(...)` recreated every render; missing `X-Resolve: 1`; `401` expired demo sessions stayed stuck showing generic error toast. | Memoized client via `useMemo`, added `X-Resolve: 1`, and added `handleAuthError` redirecting cleanly on `401`. |

## Earlier R5.1 Fixed Bugs (Verified in `mvn -B verify` 39/39)
| ID | Severity | File | Status |
|---|---|---|---|
| BUG-01 | HIGH | `Delivery.java` | FIXED — decoupled RabbitMQ publisher confirms from PostgreSQL TX locks |
| BUG-02 | HIGH | `Automation.java` | FIXED — indexed CTEs in `route()` + `historyQuiet()` to eliminate duplicate `push()` UNION queries |
| BUG-03 | MEDIUM | `TicketService.java` | FIXED — priority `[1-4]` regex validated before SQL `UPDATE` |
| BUG-04 | MEDIUM | `TicketService.java` | FIXED — eliminated double `access.ticket()` query on `assign` / `REOPENED` |
| BUG-05 | MEDIUM | `TicketService.java` | FIXED — removed duplicate `bot.history()` `push()` on state transitions |
| BUG-06 | LOW | `Desk.java` | FIXED — extracted `AdminService.java` & `AttachmentService.java` (477 → 228 lines) |
| BUG-07 | MEDIUM | `Rules.java` | FIXED — protected guard words from suffix stemming (`FifthTest.intent` + `evaluation5.csv` F1=80.0%) |

## Remaining Items Before Full Production Claim
| ID | Severity | Area | Details |
|---|---|---|---|
| REM-01 | HIGH | Performance verification | Re-run matched `k6` 50-VU / 100-VU ladder on local Docker Compose stack to measure actual p95 after R5.1 fixes. |
| REM-02 | MEDIUM | Frontend bundle | `main.tsx` is ~1,300 lines and main JS chunk is ~918 kB (283 kB gzip). Add `manualChunks` in `vite.config.mts` and split remaining tabs when convenient. |
| REM-03 | MEDIUM | Security / prod | In `application-prod.properties`, also set `server.forward-headers-strategy=framework` when deployed behind a reverse proxy, and verify `JWT_SECRET` strength. |
| REM-04 | LOW | Browser console noise | Initial load calls `POST /api/v1/auth/refresh`, producing a harmless `401 (Unauthorized)` console log for unauthenticated visitors. |
| REM-05 | LOW | Cold starts & demo limits | Render free tier sleeps after 15 min idle (30–60s cold start); external SMTP/Redis/RabbitMQ and public file uploads are intentionally disabled in `demo` profile. |
| REM-06 | LOW | Human QA & reports | Manual screen-reader audit, combined E2E JaCoCo ≥80% branch target, and Word/PDF report regeneration remain open. |
