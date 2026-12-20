# ResolveX delivery log

## Revision 3 · local verification

- Rebuilt and tested the Java service, TypeScript client and both Docker images. PostgreSQL Testcontainers ran without skips. Fresh, isolated API and browser fixtures exercised the application without changing the user's demo.
- The combined evidence covers 153 passing checks. See docs/reports/functional-appendix.csv for per-check references. The previous Grafana checks and comparative experiments remain marked as earlier evidence.
- Five-minute closed-loop tests reached 250 and 500 virtual users on 100,040 synthetic tickets. See benchmarks/raw-results/stress.json and stretch.json. These runs preceded the optional scanner addition and did not upload files.
- Added opt-in Windows Defender scanning with bounded process concurrency. Tested a clean upload, ownership checks, local production TLS, a restricted PostgreSQL role, HSTS, secure cookies, and recovery of an unsent notice after terminating and restarting a dedicated test broker. Replaying the committed message did not duplicate mail.
- Added dedicated test launchers, evidence checks for the ZIP and expanded GitHub Actions configuration. No repository was published.

## Still unverified
- Remote Actions execution and deployment to an external production system. There is no connected repository for this folder.
- A crash after SMTP acceptance but before database commit. SMTP offers no transactional coupling with PostgreSQL.
- A 500-user mixed-write workload, formal user accessibility review and malicious file challenge testing. The clean upload check is not antivirus certification.


## Historical verification · revision 2
- The latest evidence contains 119 checks, all passing. Coverage across Java unit, integration and instrumented service activity reached 92.52% of lines and 71.00% of branches. Load iterations are excluded from the check count.
- Added V3 schema changes, versioned Spring Data JPA routing configuration, additional skills, separate department and category locks, profile preferences, incident history, WebSocket invalidation and a dashboard cache.
- Verified Testcontainers PostgreSQL, Mockito, Vitest, linting, the Vite build, Java builds and both Docker images. All three roles passed through Nginx. Chrome and Edge passed eight automated axe scans across four views.
- Verified 11 provisioned Grafana panels, the API and RabbitMQ scrape targets and Chrome rendering. An initial run hit API startup before readiness. A separate Grafana query failed to send credentials preemptively. Both checks were fixed and rerun.
- Completed 40 mixed workflows and a separate 200 iterations/s target trial on an isolated synthetic database. API latency improved with Redis and email queueing. Outbox delivery completion was slower than inline SMTP. See the report for measurements.
- Generated new Markdown, DOCX, PDF and detailed test evidence. Use scripts/reporting/package.py to create a source archive excluding credentials and generated build trees.

## Scope at the end of revision 2
No 250 or 500 user run was attempted after observing laptop memory pressure. The full GitHub Actions workflow was not executed remotely. Production HTTPS deployment, broker crash recovery, native antivirus scanning, accessibility review by users and sustained write saturation testing remain unverified. Desk still combines several domains. The title classifier was checked on synthetic templates, not an independent real-world sample.

## Earlier milestones
### First build
Workspace inspected. Dependency installation started.
Schema, API and workflow logic written. Corrected mail import after compilation.
JAR packaged. Flyway applied. Fixed date alias and JDBC numeric mapping. Live API and browser checks passed on small synthetic dataset. Index experiment recorded.

## Verification
- Packaged Java 21 bytecode with JDK 23.0.2. Vite production build and TypeScript check passed. Bundle size warning remains.
- Tested both Flyway migrations, three roles, incident grouping, concurrent acceptance, private files, session rotation and recovery. Verified extras using real PostgreSQL, Redis, RabbitMQ and Mailpit. Actuator was scraped through a separate management port.
- Ran 70 checks in the latest suite. Raw files live under benchmarks/raw-results. Local profile measurements are documented in the report.
- Validated Compose configuration. GitHub Actions and container image builds were not verified. Chrome desktop and mobile-sized screenshots are under docs/screenshots.


## Revision 4 checkpoints

- 2026-12-19T18:43:50+05:30 | R4 start. Original ZIP verified. R3 tests are historical. Next implement claims, review snapshots and payload binding. See RESUME.md.

- 2026-12-19T18:45:39+05:30 | Groups 1-3 code saved. ClaimService, IncidentReview and Queues added, reopening and retry checks wired. Not verified yet. Next add contention fixtures and run build.

- 2026-12-19T18:48:25+05:30 | Groups 1-3 core passed 18 isolated checks. UI build passed. Group 4 edits to Auth, Delivery, V4 migration, LiveUpdates and ApiErrors require a fresh build. Next add admin replay UI, CSV/PDF and safety tests. R3 archive untouched.

- 2026-12-20T09:08:43+05:30 | Group 4 source limit, bounded JSON, failed event inspection, versioned replay and live session checks saved. Groups 5-6 QueueRepository, Reports, Operations components and new tests saved. Next rerun updated UI and full Maven, test API and browser.

- 2026-12-20T09:11:38+05:30 | Groups 4-6 UI and Java builds passed. Replay check failed because a committed duplicate was excluded from dispatch. Preserve r4-replay-failed.json, adjust publisher and rerun. Group 7 routing metrics added, group 8 seed and workload drafted. Next run bounded mixed ladder and regression.

- 2026-12-20T09:13:04+05:30 | R4 09:13. 18 P0 tests passed on early run. Email replay and admin browser failures retained. Updated backend rebuilding, follow work/r4m2.log, r4prod.log, r4full.log and r4cov.log. Ladder ready using RX_LADDER=1 and RX_K6 absolute path. R4 report generation and verification still pending. Checkpoint ZIP contains old reports, not final results.

- 2026-12-20T09:19:17+05:30 | Production injection missing sequence grant corrected after failed attempts, rerun needed. Current isolated suite in work/r4full.log. R4 docs revised. Next production, image, ladder, reports.

- 2026-12-20T09:21:32+05:30 | 102 isolated checks passed including 30 contention and privacy cases. Screens inspected. CI YAML parsed. SMTP retest and mixed ladder queued. Next image build then report and archive verification.

- 2026-12-20T09:25:05+05:30 | 182 current checks pass before new image tests. Test mail grant fixed, one injected rollback produced two copies. V3 template copy upgraded. Benchmark mail port fixed after readiness timeout. 10k fixture verified and 3 measured comparison rounds saved. Mixed k6 in progress. First run ignored unsupported top-level gracefulRampDown, removed for later profiles.

- 2026-12-20T09:29:50+05:30 | 15 UI checks passed after admin editor work. All 4 load levels ran. 1582 workflows, 23300 requests, 0 workflow and HTTP failures. 100 VU p95 858 ms missed 600 ms threshold. Peak unconsumed outbox 4409. Next image verification, report generation and ZIP.

- 2026-12-20T09:32:39+05:30 | 10/10 Docker checks passed including rejection, role change and editing. Browser test CSP wait fixed. Next verify dashboard then regenerate artifacts and verify package.

- 2026-12-20T09:34:34+05:30 | R4 reports regenerated and all 16 PDF pages inspected. 198 of 198 functional checks passed, 93.74% lines and 74.55% branches. 11 Grafana queries successful, 5xx had no sample. Missing optional profile simulation passed. Seven phases with partial items in docs/ACCEPTANCE.md. Resume at phase 16 latency and notification backlog. Verify the R4 ZIP after packaging.

- 2026-12-20T09:34:46+05:30 | R4 verification passed for 246 files, all evidence references and CRC. Resume from RESUME.md and docs/ACCEPTANCE.md. Repackaged with this ledger entry.

- 2026-12-20T14:47:48+05:30 | 1/8 R4 matched 246 archive files. Git fb1c39b clean with sanitized evidence. Next optimize Delivery, Automation and Desk, run Maven verify. See ../ResolveX-R5-Master.md.

- 2026-12-20T14:52:14+05:30 | Group 2 implemented. Maven 39 passed. Rollback one copy and review acknowledgement passed. R5 UI and isolated suite in progress. Next run Fifth.java then RX_LADDER=1 isolated.py with RX_K6 absolute path, reports and local commit.

- 2026-12-20T14:56:09+05:30 | Group 3 and local regression: UI 16 passed, 107 isolated checks passed. Keyboard, six widths and Chrome/Edge axe included. Lessons and 75 Q&A written. Check next work/r5ladder.log, r5image.log and r5panel.log before packaging.

- 2026-12-20T15:01:16+05:30 | 40 new test pairs R4 27.6 F1 R5 70.6. Ladder 5 and 25 passed, 50 failed at 612.21 ms. All 3123 notices drained, 100 SKIPPED. Do not escalate. Next confirm image and dashboard runs, sanitize evidence, render PDF and verify ZIP. No push.

- 2026-12-20T15:04:45+05:30 | R5 local release verified. 296 files, 215 checks, 17 pages. See docs/ResolveX-Revision-5-Pending-Work.md for eight partial phases. Next profile 50-user latency and database waits before any escalation. Keep remote R4 unchanged. Repack after this ledger entry and verify via python scripts/reporting/verify_bundle.py.

## Revision 5.1 checkpoint (2026-12-20)
- **Branch:** `revision-5.1` (from R4 `main` `fb1c39b`; R5 baseline commit `aa76ab1`).
- **Completed & Verified:**
  - `Delivery.java`: decoupled RabbitMQ publisher confirms from PostgreSQL `@Transactional` row locks (short lease claim + batch confirm update).
  - `Automation.java` & `TicketService.java`: indexed CTEs in `route()`, `historyQuiet()` to eliminate redundant `push()` UNION queries, single `access.ticket()` lookup, priority `[1-4]` validation moved before SQL `UPDATE`.
  - `V6__r51_perf_and_demo.sql`: 4 hot-path performance indexes + isolated `demo_*` workspace tables.
  - Refactored `Desk.java` (477 → 228 lines) by extracting `AdminService.java` and `AttachmentService.java`.
  - Added Recruiter Live Demo (`DemoService.java`, `DemoController.java`, lazy-loaded `DemoApp.tsx`, `ErrorBoundary.tsx`, `application-demo.properties`) with strict JWT workspace isolation and `Access.current()` defense-in-depth (`403` for demo tokens on real endpoints).
  - Upgraded `Rules.java` incident detection (synonyms, Hinglish, safe stemming protecting guard words): `evaluation5.csv` test split (`n=40`) reached **F1 = 80.0%** (P=100%, R=66.7%, FP=0; up from R4 27.6% / R5 70.6%).
  - Added `Dockerfile` (single-service React + Spring Boot), `render.yaml`, `docs/ResolveX-Free-Tier-Hosting-Comparison.md`, `docs/ResolveX-Final-Resume-Content.md`, `docs/ResolveX-Final-Live-Demo-Guide.md`, `docs/ResolveX-Final-Completion-Report.md`.
  - Tests: `mvn -B verify` **39/39 PASSED** (Flyway V1–V6, PostgreSQL 16 Testcontainers); Frontend Vitest **16/16 PASSED**, `tsc && vite build` PASSED.
- **Open / Next:** Matched k6 50/100-VU ladder rerun on local Docker Compose stack; Render Free + Neon Free PostgreSQL live deployment (requires user OAuth login).
