# ResolveX

# Test and performance report

Enterprise IT incident management and automation platform

Release 1.0.0    /    Local verification    /    20 December 2026

## 1    Project overview

Employees open support requests, engineers work a scoped queue and administrators coordinate incidents. A React client uses a Spring Boot application backed by PostgreSQL. Optional Redis and RabbitMQ services cache catalog data and deliver notifications.

Revision 5. Built from the local R4 snapshot. The evidence covers a local development build and synthetic records. No production traffic or adoption is represented.

## Contents

| Page | Sections |
|---|---|
| 2 | Summary and environment |
| 3 | Functional and unit tests |
| 4 | Integration, UI and end-to-end tests |
| 5 | Security controls |
| 6 | Load and optimization |
| 7 | Incident and assignment evaluation |
| 8 | Performance charts |
| 9 | Resource sampling |
| 10 | Defects, limitations and appendix |
| 11 | Revision 2 load and automation experiments |
| 12 | Docker and monitoring verification |
| 13 | TLS and broker recovery |
| 14 | Historical read profiles |
| 15 | Mixed workflows |
| 16 | Recovery and incident review |
| 17 | R4 and R5 comparison |

# 2    Executive summary

The functional count excludes load tests. At 50 users, HTTP p95 missed the 400 ms gate. The runner skipped 100 users. All three runs drained their queues. See pages 15 to 17.

| Executed | Passed | Failed | Skipped |
|---|---|---|---|
| 215 | 215 | 0 | 0 |

## Coverage and load

JaCoCo measured 93.24% line and 74.95% branch coverage across unit tests and the instrumented application. The line target was 80%. Historical read profiles are summarized on page 6.

Pages 6, 8, 11 and 14 retain earlier benchmarks. Page 15 covers current mixed writes. Earlier failed attempts and load profiles are excluded from the functional count.

# 3    Test environment

| Component | Observed configuration |
|---|---|
| Host | Intel Core i5-1340P, 16 GB installed, 16,409,232 KiB visible |
| System | Windows 11 Home Single Language, Docker Desktop client 29.9.3 |
| Runtime | JDK 23.0.2 targeting Java 21, Node 24.8.0, Python 3.12 |
| Database | PostgreSQL 16.15, 256 MiB fixture, mixed test pool of eight |
| Optional services | Redis 7.4 and RabbitMQ 4.1 image tags, 160 MB and 512 MB |
| Application | 384 MB main, 320 MB baseline and 256 MB revision benchmark heaps, Spring Boot 3.5.12, JaCoCo 0.8.13 |
| Generator | k6 1.0.0 on the same laptop, shared CPU and memory |
| Dataset | 1,000 functional and 10,000 mixed fixtures. Historical database up to 100,000 tickets |

Chrome was launched headlessly through Playwright. The index microbenchmark used a separate temporary relation. Version labels for the optional services describe image tags.

# 4    Functional results

| Module | Checks | Passed | Failed | Skipped |
|---|---|---|---|---|
| Database | 3 | 3 | 0 | 0 |
| Java | 36 | 36 | 0 | 0 |
| React | 16 | 16 | 0 | 0 |
| live | 17 | 17 | 0 | 0 |
| browser | 11 | 11 | 0 | 0 |
| security | 11 | 11 | 0 | 0 |
| extras | 4 | 4 | 0 | 0 |
| admin | 6 | 6 | 0 | 0 |
| recovery | 7 | 7 | 0 | 0 |
| revision | 13 | 13 | 0 | 0 |
| a11y | 8 | 8 | 0 | 0 |
| compose | 10 | 10 | 0 | 0 |
| r4 | 30 | 30 | 0 | 0 |
| production | 38 | 38 | 0 | 0 |
| observability | 5 | 5 | 0 | 0 |

See functional-appendix.csv beside this document for each ID, scenario, expectation, status, elapsed milliseconds and evidence file. Live timings include intervening setup. The SLA assertion reads a saved SQL result and does not time the scheduler.

# 5    Unit test report

JUnit and container suite time 22.55 s. React test durations sum to 1269.9 ms. Coverage below combines the server run with JUnit. Nested classes are grouped with their owners.

| Module | Line coverage | Branch coverage |
|---|---|---|
| API | 92.06% | 74.78% |
| Security | 92.59% | 67.59% |
| Routing | 92.59% | 93.18% |
| Background | 86.89% | 84.00% |
| Live events | 89.29% | 58.33% |
| Analytics | 91.21% | 68.18% |
| Bootstrap | 100.00% | 83.33% |
| New modules | 98.48% | 73.46% |

Coverage includes the new local HTTPS and recovery fixture. The separately gated timing probe did not run under this coverage agent.

# 6    Integration

Flyway ran on a real PostgreSQL container. A two-request race used one ticket version. Tests checked the success and conflict codes, deduplicated creation, catalog invalidation, outbox publication, consumption and Mailpit receipt. Testcontainers verified a fresh migration, outbox and SLA boundaries. Page 13 covers an isolated broker outage.

# 7    Frontend

Vitest and Testing Library exercise role navigation, empty results and links. Playwright checked viewport overflow at 1440 and 390 pixels. Axe scanned sign-in, overview, team and settings in Chrome and Edge. Formal accessibility audits and Firefox or Safari checks were NOT RUN.

# 8    End-to-end workflows

Chrome covered sign-in, employee creation, file round trip, resolution, reopening and CSV export. Reassignment used the API. Chrome also verified bulk resolution and article publication. The overdue fixture supplied evidence for SLA events.

![desktop](../screenshots/desktop.png)

Admin overview with synthetic records. Additional images are in docs/screenshots.

# 9    Security controls

| Control check | Result |
|---|---|
| Anonymous denied | PASSED |
| Audit restricted | PASSED |
| Ownership enforced | PASSED |
| Internal notes excluded | PASSED |
| HttpOnly SameSite refresh cookie | PASSED |
| Refresh rotation | PASSED |
| Missing CSRF header denied | PASSED |
| Input validation | PASSED |
| File signature rejection | PASSED |
| Team management restricted | PASSED |
| Employee note rejected | PASSED |
| Logout revokes refresh | PASSED |
| Logout invalidates access token | PASSED |
| Login throttling | PASSED |
| Scheduled thresholds once each | PASSED |
| Admin provisions employee | PASSED |
| Recovery request accepted | PASSED |
| Reset code accepted once | PASSED |
| New password accepted | PASSED |
| Account epoch invalidates old JWT | PASSED |
| Prometheus off public port | PASSED |
| Management port exposes metrics | PASSED |

## Verification boundaries

Local requests tested access boundaries with separate seeded accounts. Session checks used a copied test cookie before rotation and logout. A mislabeled text file exercised signature rejection. A synthetic unknown address exercised account throttling.

Code inspection covered BCrypt, digest storage, short-lived JWTs, bound SQL parameters, protected download routes and plain-text rendering. Development cookies use HTTP. Local TLS and file checks appear on page 13. No adversarial payloads were tested.

Logout clears the token digest checked at every API read. Session revocation on account changes uses the database epoch. Audit access is restricted, but the database does not provide tamper-proof retention.

# 10    Historical load testing

Local authenticated reads with 0.5–1.5 s think time. Profiles ramp up and down over ten seconds each. Durations are one, three and five minutes for 5, 25 and 50 users respectively. The 100-user run uses five minutes on a separate uninstrumented instance with 100,000 tickets and extras disabled. Shared-host builds and browser activity overlapped parts of testing. Earlier profiles predate optional service integration.

| VUs | Tickets | HTTP | Req/s | Avg ms | p50 | p95 | p99 | Error % |
|---|---|---|---|---|---|---|---|---|
| 5 | 1007–1008 | 270 | 4.47 | 11.33 | 8.93 | 17.94 | 82.67 | 0 |
| 25 | 1008 | 4274 | 23.74 | 7.83 | 6.22 | 15.05 | 27.2 | 0 |
| 50 | 1015 | 14500 | 48.3 | 6.08 | 5.05 | 10.59 | 13.41 | 0 |
| 100 | 100000 | 28894 | 95.89 | 7.22 | 5.55 | 12.12 | 17.44 | 0 |
| 250 | 100040 | 63973 | 212.78 | 3.79 | 2.96 | 7.2 | 10.91 | 0 |
| 500 | 100040 | 127624 | 424.12 | 4.31 | 3.37 | 8.61 | 12.93 | 0 |

| VUs | p90 ms | Max ms | CPU % | RAM % | Status |
|---|---|---|---|---|---|
| 5 | 15.66 | 99.49 | N/M | N/M | PASSED |
| 25 | 12.35 | 103.3 | N/M | N/M | PASSED |
| 50 | 9.44 | 103.71 | 50.83 | 80.65 | PASSED |
| 100 | 10.54 | 583.86 | 57.08 | 85.36 | PASSED |
| 250 | 5.9 | 245.26 | 24.5 | 83.37 | PASSED |
| 500 | 7.06 | 175.95 | 32.19 | 79.92 | PASSED |

N/M means NOT MEASURED. CPU and memory are host means from the sampled interval. Pool utilization and cache hit ratio under load were NOT MEASURED. All these read profiles exclude mutations. The dashboard cache was off in the stress and stretch profiles.

# 11    Performance optimization

| Experiment | Baseline | Optimized | Change |
|---|---|---|---|
| Index | 4.189 ms | 0.092 ms | 97.80% lower |
| Dashboard | 68.62 ms | 13.41 ms | 80.5% lower |
| Read rewrite | 831.889 ms | 32.468 ms | 96.10% lower |
| Mail API | 115.00 ms | 15.29 ms | 86.7% lower |
| Mail completion | 122.73 ms | 205.13 ms | 67.1% higher |

PostgreSQL EXPLAIN ANALYZE, 100,000 synthetic rows, creator filter and latest 20 results. Discard one warm-up per variant. Median execution time from [4.189, 4.967, 3.884] ms versus [0.165, 0.078, 0.092] ms. See index.txt. Improvement = 100 × (before − after) / before.

Query rewrite on 200 engineers and 100,000 rows. Correlated counts [791.046, 900.38, 831.889] ms versus grouped join [34.04, 31.793, 32.468] ms. Both use one warm-up and three trials. See query.txt.

Short, sequential samples are sensitive to the buffer cache. This percentage applies to that SQL statement only.

# 12    Incident detection

RulesTest.evaluate compares ten labeled titles against a VPN gateway failure. Five positives include reordered terms and a synonym case. Five negatives include unrelated issues. Normalized token cosine uses a fixed 0.80 threshold.

| TP | FP | FN | TN | Precision | Recall | F1 |
|---|---|---|---|---|---|---|
| 4 | 0 | 1 | 5 | 100.0% | 80.0% | 88.9% |

The ten comparisons took 2.706 ms together. See page 16 for batch timing. A separate test used five distinct reporters. A small, hand-labeled set cannot establish generalization.

![incident](../../benchmarks/charts/incident.png)

# 13    Assignment evaluation

| Strategy | Per-engineer counts | Skill match | Unassigned |
|---|---|---|---|
| Round robin | [15, 15, 15, 15] | 50.0% | 0 |
| Weighted | [20, 20, 10, 10] | 100.0% | 0 |

Four engineers received 60 synthetic requests with a 2 to 1 demand skew. Weighted routing favors matching skills, concentrating work. Round robin spreads work evenly. No elapsed service time or queue drain was simulated.

# 14    Historical performance charts

![profiles](../../benchmarks/charts/profiles.png)

Each panel uses its own zero baseline. Dataset and optional service changes limit cross-profile comparisons. Zero error values have no visible bar.

# 14    Coverage and historical host utilization

![coverage](../../benchmarks/charts/coverage.png)

![resources](../../benchmarks/charts/resources.png)

50-user profile, 143 observations taken approximately two seconds apart, left to right. Sampling began after startup. Average API resident memory 366.89 MB. Generator resident memory 49.68 MB and CPU 0.26% of host capacity.

100-user profile, 149 samples. Average API resident memory 368.23 MB and generator memory 66.83 MB. Host memory peaked at 89.5%. See high-resources.csv. Larger profiles are detailed on page 14.

# 15    Defect log

| ID / impact | Cause | Correction | Retest |
|---|---|---|---|
| D1 High | Mail type import | Explicit JavaMailSender import | Build succeeded |
| D2 High | SQL date alias | Explicit AS and error dispatch | Dashboard rerun |
| D3 High | Numeric JDBC mapping | Cast average to float8 | Creation rerun |
| D4 Medium | Mobile table clipping | Stack ticket fields | Chrome rerun |
| D5 High | SQL function quoting | Named dollar delimiter | Flyway rerun |

These defects were corrected. Initial HTTP failures are retained in initial-failure.txt and creation-failure.txt. A Windows JAR lock was avoided by running a separate copy.

# 16    Limitations and next steps

Next priorities are independently labeled incident data, higher-volume mixed writes on separate hardware, and provider-side deduplication. SMTP can still duplicate a delivery after a rollback.

# 17    Conclusion

The local evidence supports a portfolio demonstration of the tested paths. It does not establish enterprise capacity, deployment security or production availability.

# 18    Reproduction appendix

Run mvn clean verify in backend, then npm ci, npm test and npm run build in frontend. From the project root follow docs/TESTING.md for the real service sequence. Use scripts/testing/smoke.ps1 and set USERS per profile.

Evidence is in benchmarks/raw-results. The functional appendix links each assertion to a specific JUnit or JSON result. Stress profiles include k6 summaries, resource CSVs and ticket counts. Use scripts/reporting/report.py to rebuild this report.

# Historical workloads and R5 comparisons

The historical API ran against the separate 100,000-ticket database with optional services off. The arrival test targeted 200 iterations/s for 40 seconds between two ten-second ramps. The mixed test used up to five virtual users with think time. Durations include all HTTP requests, including authentication.

| Profile | Requests | Req/s | p95 ms | Error % | Dropped |
|---|---|---|---|---|---|
| arrival | 10065 | 167.75 | 6.7 | 0 | 0 |
| mixed | 770 | 11.98 | 70.61 | 0 | 0 |

Completed ticket workflows: 40. The aggregate arrival average includes ramps and is not a sustained throughput claim.

## Cache and delivery comparisons

Current run on 10,000 synthetic tickets with an instrumented API. See comparisons5.json. The SQL index and read rewrite studies on page 6 are historical.

One warm-up round and three measured rounds in alternating order. Each dashboard observation is the median of 18 sequential admin requests. Email observations time one fixed Mailpit notice per round. Completion includes polling until the database records consumption.

| Variant | Run 1 ms | Run 2 ms | Run 3 ms |
|---|---|---|---|
| SQL | 71.91 | 68.62 | 64.16 |
| Redis | 16.94 | 13.41 | 13.28 |
| Inline API | 121.04 | 115.0 | 112.55 |
| Queued API | 15.29 | 13.98 | 16.88 |
| Inline total | 130.86 | 122.73 | 121.76 |
| Queued total | 205.13 | 200.54 | 495.46 |

Polling every 120 ms can delay completion. Compare the API and completion medians separately on page 6. Three trials on a shared host limit precision.

## Correlation threshold study

Six thresholds were compared on 60 examples. The highest tuning F1 selected 0.8. On 60 more examples with different service names, precision was 83.3%, recall 83.3% and F1 83.3%. False positives and negatives numbered 6 and 6. Both sets reuse templates, so this measures template behavior only. See titles.csv and correlation.csv.

# Deployment and monitoring checks

Docker Desktop ran Java 21 and Nginx in a dedicated Compose project. Check results below include the built application. Monitoring uses a separate stack.

| Check | Result |
|---|---|
| employee via Nginx | PASSED |
| engineer via Nginx | PASSED |
| admin via Nginx | PASSED |
| Probe unavailable in regular demo | PASSED |
| WebSocket upgrade through Nginx | PASSED |
| Roster edit loads correct identity | PASSED |
| Five reports share a suspected incident | PASSED |
| Rejection unlinks all individual reports | PASSED |
| Role change invalidates prior access | PASSED |
| Role change closes live session | PASSED |
| Grafana database healthy | PASSED |
| 11 provisioned panels | PASSED |
| resolvex scrape healthy | PASSED |
| broker scrape healthy | PASSED |
| Dashboard rendered in Chrome | PASSED |

Grafana returned success for 11 of 11 queries. No usable sample for 5xx / s. See grafana4.json for raw series and values.

![monitoring](../screenshots/monitoring.png)

A healthy scrape verifies target connectivity. Idle services can have empty panels. No production traffic is shown.

# Revision 5    /    Operational checks

## Local TLS and recovery

A disposable production-profile instance used a private TLS certificate, isolated PostgreSQL, a dedicated RabbitMQ broker and Mailpit. The client verified the certificate and loopback IP. Application and test traffic stayed on the local host and its Docker network.

| Scenario | Elapsed ms | Result |
|---|---|---|
| TLS with trusted local certificate | 20843.0 | PASSED |
| Production has no demo users | 454.0 | PASSED |
| Restricted database role | 468.0 | PASSED |
| Public schema documentation unavailable | 125.0 | PASSED |
| Production login and secure refresh attributes | 1563.0 | PASSED |
| HSTS response over HTTPS | 0.0 | PASSED |
| JWT access over HTTPS | 1140.0 | PASSED |
| Anonymous requests denied | 47.0 | PASSED |
| Clean PNG accepted with Windows Defender enabled | 1594.0 | PASSED |
| Owner retrieves original PNG | 844.0 | PASSED |
| Cross-account download denied | 31.0 | PASSED |
| Owner cannot change priority | 63.0 | PASSED |
| Rejected change rolled back | 46.0 | PASSED |
| Unsent notice retained during outage | 1860.0 | PASSED |
| API remains available during broker outage | 47.0 | PASSED |
| Recovered publisher and consumer after restart | 30828.0 | PASSED |
| Mailpit received one notice | 15.0 | PASSED |
| Replay published | 829.0 | PASSED |
| Committed replay does not duplicate mail | 4015.0 | PASSED |
| SMTP uncertainty held after rollback | 1735.0 | PASSED |
| Unreviewed mail replay denied | 718.0 | PASSED |
| Acknowledge accepted message without replay | 47.0 | PASSED |
| Stale acknowledgment denied | 31.0 | PASSED |
| SMTP commit fault recovered | 469.0 | PASSED |
| Deferred trigger reran on acknowledgment | 422.0 | PASSED |
| No duplicate after manual reconciliation | 0.0 | PASSED |
| Override without reason rejected | 2343.0 | PASSED |
| Priority override changes deadline | 125.0 | PASSED |
| Override audit records reason | 31.0 | PASSED |
| Admin assigns unowned request | 110.0 | PASSED |
| Cannot resolve before acceptance | 78.0 | PASSED |
| Assigned engineer starts work | 94.0 | PASSED |
| Engineer resolves request | 78.0 | PASSED |
| Invalid satisfaction score rejected | 62.0 | PASSED |
| Feedback recorded in analytics | 125.0 | PASSED |
| Reopening after seven days rejected | 500.0 | PASSED |
| Owner closes request | 78.0 | PASSED |
| Closed ticket is terminal | 94.0 | PASSED |

Elapsed times include setup and polling. See production.json for the individual checks.

The outage preceded publication. See page 16 for committed replay and deferred failure.

# Historical five-minute read profiles

| Profile | Peak CPU % | Peak RAM % | Min free MiB | Peak k6 MiB |
|---|---|---|---|---|
| stress | 48.7 | 84.9 | 2427 | 124.0 |
| stretch | 55.2 | 81.1 | 3032 | 211.0 |

![extended-load](../../benchmarks/charts/extended-load.png)

Samples were taken approximately every two seconds. Values include other processes running on the laptop. CPU and RAM limits are guardrails for the test, not production service limits.

The benchmark API used a 256 MiB heap and four JVM-visible processors. Each user signed in separately against the isolated database. Profiles ramp up over 45 seconds, hold for 210 seconds and ramp down over 45 seconds. The 250-user launcher column tracks the wrapper. Separate JVM observations in stress-jvm.csv begin after startup.

These measurements apply to the authenticated read path. The later optional upload scanner was disabled. Remote CI, public deployment, malware challenge testing and independent usability review remain outside this local run.

# Revision 5    /    Mixed workflows

A user lists tickets, creates one, accepts, comments and resolves, then reads analytics and articles. Every third iteration adds a reopen cycle. The instrumented API uses a 256 MiB heap.

Initial synthetic data included 10,000 tickets across 3 departments and 7 states, 4805 ratings, 100 attachments and 12 incident links. Later runs retain earlier writes.

| Target | HTTP | Req/s | Done | p95 ms | HTTP % fail | Flow % fail |
|---|---|---|---|---|---|---|
| 5 | 918 | 14.59 | 64 | 96.41 | 0 | 0 |
| 25 | 4181 | 65.29 | 287 | 226.81 | 0 | 0 |
| 50 | 6029 | 96.68 | 409 | 612.21 | 0 | 0 |

Done counts verified workflows. Closed-loop ramps include sign-in and warm-up. Each profile schedules 15 seconds up, 30 flat and 15 down, with six seconds between levels. No fixed arrival target applies. Escalation stops at 1% errors or p95 of 150/250/400/600 ms by level, or on laptop pressure.

## Operation latency at p95 in milliseconds

| Target | create | accept | comment | resolve | reopen |
|---|---|---|---|---|---|
| 5 | 328.0 | 74.0 | 64.0 | 169.3 | 155.5 |
| 25 | 478.2 | 229.8 | 178.1 | 218.7 | 529.3 |
| 50 | 782.9 | 531.4 | 477.4 | 582.3 | 523.4 |

| Target | CPU % | RAM % | k6 MiB | API MiB | Pool busy | Exhausted |
|---|---|---|---|---|---|---|
| 5 | 40.4 | 78.0 | 36.0 | 375.0 | 2.0 | 0.0 |
| 25 | 43.7 | 77.9 | 48.0 | 395.0 | 8.0 | 0.0 |
| 50 | 82.8 | 78.5 | 59.0 | 408.0 | 8.0 | 0.0 |

Maxima are sampled every two seconds. Eight database slots are available. Catalog totals include admin probes. N/M means NOT MEASURED. Outstanding includes unsent and unconsumed outbox rows. Delay covers processed attempts only.

| Target | Outstanding peak | Retried peak | Mean delay s | Cache hits | Misses |
|---|---|---|---|---|---|
| 5 | 3.0 | 0.0 | 0.14 | 44 | 0 |
| 25 | 11.0 | 0.0 | 0.22 | 42 | 2 |
| 50 | 433.0 | 0.0 | 4.88 | 38 | 0 |

PASSED 5 target • peak 5 users, 1.02 iterations/s, 0 reported drops. See mixed5-5.json and matching CSV.

PASSED 25 target • peak 25 users, 4.48 iterations/s, 0 reported drops. See mixed5-25.json and matching CSV.

FAILED 50 target • peak 50 users, 6.56 iterations/s, 0 reported drops. See mixed5-50.json and matching CSV.

NOT RUN or incomplete without summary at 100 users. See the progress ledger for stop conditions.

# Revision 5    /    Recovery and incident review

Outstanding notifications peaked at 433. The publisher selects up to 32 IDs per 120 ms interval. A completed HTTP workflow can still leave pending notifications. The disposable stack was removed after testing. Drain observations are in mixed5-*-drain.json.

## Conflicts and privacy

Two eligible engineers submitted the same version concurrently. The test requires one success, one conflict, one owner and one claim event. A second test checks the last capacity slot. The export checks cover formula escaping, private notes, date validation and a PDF text readback. See r4.json.

The incident fixture reviews 25 linked records across two pages. A late report and a prior resolution each invalidate the earlier preview. A fresh resolution must preserve the earlier repair and leave an individual event for each newly resolved request.

Time from batch start to observed grouping was 193.71 ms including client overhead. Database timestamps inside one transaction cannot measure delivery time. See cluster-timing.json.

## Separate synthetic language check

| TP | FP | FN | TN | Precision | Recall | F1 |
|---|---|---|---|---|---|---|
| 12 | 1 | 9 | 18 | 92.3% | 57.1% | 70.6% |

40 synthetic pairs were reserved from tuning. The fixed 0.80 rule misses paraphrases and can match similar wording about different failures. These examples measure a deterministic rule. See evaluation5.csv.

## Fault injection and earlier failures

Mailpit received 1 copy or copies of the test notice after a deferred database failure. The database flagged the notice for review. Replaying an already committed ID separately produced no extra mail. Exactly-once SMTP is unsupported.

Earlier failures are retained in r4-*.json. Corrections covered dispatch of a previously consumed ID, waiting for the saved admin status and granting the test role access to the fault injection sequence. See production.json for the final run.

Hosted CI and publication are BLOCKED pending authorization. Independent review needs participants. New read stress tests and full cross-browser testing were NOT RUN.

# Revision 5    /    Measured changes

Both releases started with 10,000 synthetic tickets. The R5 pool increased from five to eight slots, routing history writes were consolidated and the outbox interval changed. These single runs measure the combined configuration. Shared host activity and differing write counts limit attribution.

| VUs | R4 p95 | R5 p95 | Delta | Events | Done | Left | Drain s |
|---|---|---|---|---|---|---|---|
| 5 | 68.3 | 96.4 | +41.2% | 261 | 261 | 0 | 0.42 |
| 25 | 89.0 | 226.8 | +154.7% | 1179 | 1179 | 0 | 0.41 |
| 50 | 267.7 | 612.2 | +128.7% | 1683 | 1683 | 0 | 0.48 |

Latency in ms. Negative changes are faster. Drain time starts after generator termination and includes polling overhead. Counts describe events created during each stage. Left covers the entire outbox.

## Mail recovery

R4 recorded two copies after a forced rollback. R5 commits delivery intent before contacting SMTP. On uncertainty the operator checks the mailbox and can acknowledge delivery without resending. A mistaken manual retry can still duplicate mail.

## Title comparison at threshold 0.80

| Set | Rule | TP | FP | FN | TN | F1 |
|---|---|---|---|---|---|---|
| legacy | baseline | 6 | 3 | 6 | 9 | 57.1% |
| legacy | current | 6 | 0 | 6 | 12 | 66.7% |
| validation | baseline | 0 | 1 | 5 | 4 | 0.0% |
| validation | current | 5 | 0 | 0 | 5 | 100.0% |
| test | baseline | 4 | 4 | 17 | 15 | 27.6% |
| test | current | 12 | 1 | 9 | 18 | 70.6% |

The original 24 pairs informed development. The separate validation and test pairs were hand written after the rules were fixed. These are synthetic, not an independent field validation. See tests/fixtures/fifth.csv and benchmarks/scripts/Fifth.java.
