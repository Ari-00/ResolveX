# ResolveX milestones
1. Build and migrate PostgreSQL. Implement authentication and record boundaries.
2. Implement routing, state changes, SLA and incident correlation in transactions.
3. Connect the responsive role workspaces.
4. Exercise real workflows and measure local behavior.
5. Package infrastructure, evidence, reports and interview notes.

## Revision 4
1. Atomic claim and capacity. 2. Incident review. 3. Safe retries and SLA. 4. Security and outbox recovery. 5. Service extraction. 6. UI and exports. 7. Telemetry. 8. Representative mixed workloads. 9. QA. 10. Evidence and release.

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
