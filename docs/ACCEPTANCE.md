# Revision 5 acceptance review

The 23 phase rows use local acceptance evidence. COMPLETE applies to the stated local scope. PARTIAL identifies work still open even where individual tests pass. The latest r4.json is the contention test rerun. Raw filenames are relative to benchmarks/raw-results unless a project path is shown. The hosted portion of phase 19 is BLOCKED pending permission.


|Phase|Requirement|Location|Check|Evidence|Status|Next action|Blocker|
|---|---|---|---|---|---|---|---|
|1|Architecture|TicketService, ClaimService, QueueRepository, Desk|verify|TEST-rx.DatabaseTest.xml|PARTIAL|Further extract administration and attachments|–|
|2|UX and navigation|frontend|browser|browser.json, a11y.json|PARTIAL|Full assistive and keyboard review pending. See VIEW-AUDIT.md|–|
|3|Authentication and scope|Access, Auth|security|security.json, revision.json|COMPLETE|Role change verified in compose.json|–|
|4|Ticket lifecycle|Desk|verify-api|live.json, r4.json|COMPLETE|Keep request-key contract|–|
|5|Routing and capacity|Automation, Rules|contention|r4.json|COMPLETE|Measure larger candidate pools separately|–|
|6|SLA|Automation.scan|verify|TEST-rx.DatabaseTest.xml, r4.json|COMPLETE|Keep boundary and recipient fixtures|–|
|7|Incidents|Automation, IncidentReview|Fifth.java and contention|evaluation5.csv, r4.json, cluster-timing.json|PARTIAL|Independent field labels unavailable|–|
|8|Database|db/migration|ladder and verify|upgrade.json, TEST-rx.DatabaseTest.xml|COMPLETE|Copy used SQL scripts. Clean install used Flyway|–|
|9|Concurrency|Desk.change|contention|r4.json|COMPLETE|Preserve both claim tests|–|
|10|Redis and messaging|Catalog, Delivery|extras|extras.json, r4.json, smtp-window.json|COMPLETE|Review uncertain sends before replay|–|
|11|Security|Guardrails, UploadScanner|production|production.json, r4.json|PARTIAL|Verify Linux scanner, dependency advisory review and complete expiry matrix|–|
|12|Analytics|Analytics, frontend|browser|r4.json, browser.json|COMPLETE|Use smaller date ranges over 10,000 rows|–|
|13|Monitoring|infrastructure/grafana|panels|grafana4.json, observability.json|COMPLETE|11 queries accepted. No 5xx sample|–|
|14|Synthetic data|scripts/seed|ladder|seed5.json|COMPLETE|Synthetic data only|–|
|15|Automated QA|tests/e2e|isolated|ui.json, a11y.json, r4.json|PARTIAL|Add redacted failure traces and improve branch coverage|–|
|16|Workloads|tests/performance|ladder|mixed5-*.json|PARTIAL|50 users failed latency gate. 100 skipped|–|
|17|Optimization|benchmarks/scripts|ladder|comparisons5.json, mixed5-*.csv|PARTIAL|Profile SQL waits and repeat controlled trials|–|
|18|Laptop safety|scripts/testing|ladder|mixed5-*.csv|COMPLETE|Keep host limits enabled|–|
|19|Delivery|compose.yaml and .github|image|compose.json, ci-local.json|PARTIAL|Local build passed. Hosted run not authorized|No remote authorization|
|20|Reports|scripts/reporting|bundle|docs/reports/functional-appendix.csv|COMPLETE|Verify after each repackage|–|
|21|Documentation|README.md and docs|bundle|README.md|COMPLETE|See API and diagrams|–|
|22|Interview|docs/INTERVIEW-PREPARATION.md|bundle|docs/learning/README.md, docs/ResolveX-Revision-5-Interview-Guide.md|COMPLETE|See both project guides|–|
|23|Portfolio|docs/RESUME-BULLETS.md|bundle|docs/RESUME-BULLETS.md|COMPLETE|Keep historical read results separate|–|

Run mvn -B clean verify from backend for verify. API, browser, security, extras and contention checks run via python tests/e2e/isolated.py. Run python tests/e2e/production.py for production, python tests/e2e/image_check.py for image, python tests/e2e/panels.py for panels, python benchmarks/scripts/compare.py in the isolated benchmark profile and python scripts/reporting/verify_bundle.py for bundle.

For ladder, set RX_LADDER=1 and RX_K6 to the absolute executable path for python tests/e2e/isolated.py. Timing comparisons run automatically. Use the application metrics scrape for panel-series.json. A matched name alone does not verify the whole dashboard.
