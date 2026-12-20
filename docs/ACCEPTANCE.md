# Revision 4 acceptance matrix

Baseline evidence is historical until a revision entry explicitly records a fresh result. Seven phases retain partial items. A local pass applies to the listed tests. Hosted CI, external review and publication remain unverified. Paths to raw results are relative to benchmarks/raw-results. Java modules are under backend/src/main/java/rx. A dash in the blocker column means work is locally actionable.

|Phase|Requirement|Location|Check|Evidence|Status|Next action|Blocker|
|---|---|---|---|---|---|---|---|
|1|Architecture|ClaimService, QueueRepository, Reports, Desk|verify|TEST-rx.DatabaseTest.xml|PARTIAL|Move remaining Desk SQL out of controller|–|
|2|UX and navigation|frontend|browser|browser.json, a11y.json|PARTIAL|Complete manual keyboard review across all views|–|
|3|Authentication and scope|Access, Auth|security|security.json, revision.json|PASSED locally|Role change verified in compose.json|–|
|4|Ticket lifecycle|Desk|verify-api|live.json, r4.json|PASSED locally|Keep request-key contract|–|
|5|Routing and capacity|Automation, Rules|contention|r4.json|PASSED locally|Measure larger candidate pools separately|–|
|6|SLA|Automation.scan|verify|TEST-rx.DatabaseTest.xml, r4.json|PASSED locally|Keep boundary and recipient fixtures|–|
|7|Incidents|Automation, IncidentReview|contention|r4.json, cluster-timing.json, heldout.csv|PARTIAL|Evaluate independently labeled paraphrases|–|
|8|Database|db/migration|ladder and verify|upgrade.json, TEST-rx.DatabaseTest.xml|PASSED locally|Copy used SQL scripts. Clean install used Flyway|–|
|9|Concurrency|Desk.change|contention|r4.json|PASSED locally|Preserve both claim tests|–|
|10|Redis and messaging|Catalog, Delivery|extras|extras.json, r4.json, smtp-window.json|PASSED locally|SMTP duplicates remain possible|–|
|11|Security|Guardrails, UploadScanner|production|production.json, r4.json|PARTIAL|Cross-platform scanner deployment unverified|–|
|12|Analytics|Analytics, frontend|browser|r4.json, browser.json|PASSED locally|Use smaller date ranges over 10,000 rows|–|
|13|Monitoring|infrastructure/grafana|panels|grafana4.json, observability.json|PASSED locally|11 queries accepted. No 5xx sample|–|
|14|Synthetic data|scripts/seed|ladder|seed4.json|PASSED locally|Synthetic data only|–|
|15|Automated QA|tests/e2e|isolated|ui.json, a11y.json, r4.json|PARTIAL|Extend trace redaction and browser matrix|–|
|16|Workloads|tests/performance|ladder|mixed4-*.json|PARTIAL|100 VU p95 exceeded 600 ms. Investigate backlog|–|
|17|Optimization|benchmarks/scripts|ladder|comparisons4.json|PARTIAL|SQL experiments retained as historical|–|
|18|Laptop safety|scripts/testing|ladder|mixed4-*.csv|PASSED locally|Keep host limits enabled|–|
|19|Delivery|compose.yaml and .github|image|compose.json, ci-local.json|PASSED locally|Hosted execution requires authorization|No remote authorization|
|20|Reports|scripts/reporting|bundle|docs/reports/functional-appendix.csv|PASSED locally|Verify after each repackage|–|
|21|Documentation|README.md and docs|bundle|README.md|UPDATED|See API and diagrams|–|
|22|Interview|docs/INTERVIEW-PREPARATION.md|bundle|docs/INTERVIEW-PREPARATION.md|UPDATED|See both project guides|–|
|23|Portfolio|docs/RESUME-BULLETS.md|bundle|docs/RESUME-BULLETS.md|UPDATED|Keep historical read results separate|–|

Run mvn -B clean verify from backend for verify. API, browser, security, extras and contention checks run via python tests/e2e/isolated.py. Run python tests/e2e/production.py for production, python tests/e2e/image_check.py for image, python tests/e2e/panels.py for panels, python benchmarks/scripts/compare.py in the isolated benchmark profile and python scripts/reporting/verify_bundle.py for bundle.

For ladder, set RX_LADDER=1 and RX_K6 to the absolute executable path for python tests/e2e/isolated.py. Timing comparisons run automatically. Use the application metrics scrape for panel-series.json. A matched name alone does not verify the whole dashboard.
