# RESUME BULLETS

## Resume
- Built a React and Spring Boot incident desk with PostgreSQL-backed ticket workflows, role-scoped queues and SLA escalation.
- Implemented weighted routing and explainable incident grouping with distinct-reporter checks and administrator review.
- Verified conflicting ticket updates with concurrent requests and measured a PostgreSQL composite index on 100,000 synthetic rows.

## Project
ResolveX is a local portfolio application for tracking IT requests from submission through resolution and reopening. It combines role-based access, SLA monitoring, an auditable decision history and a transactional notification outbox. Verification uses real local services and synthetic traffic.

## GitHub
IT service desk with Java, React, PostgreSQL, deterministic routing, incident correlation and reproducible local verification.

## LinkedIn
I built ResolveX to explore how support teams can group duplicate reports while keeping an individual ticket history. I tested a concurrent acceptance race, measured an isolated SQL index change and checked the full employee-to-engineer workflow in Chrome. All records and load were synthetic.

## Keywords
Java 21, Spring Boot, Spring Security, JDBC, PostgreSQL, Redis, RabbitMQ, Flyway, Docker Compose, JWT, React, TypeScript, JUnit, Vitest, Playwright, JaCoCo, k6.

## Optional measured result
Load-tested an authenticated read workload with 100 virtual users and 100,000 synthetic PostgreSQL tickets, recording 95.89 requests/s and 12.12 ms p95 over five minutes on a shared local laptop.

## Revision 2 evidence
- Verified 119 automated checks across the Java backend, React UI, Docker deployment and monitoring stack. Combined Java coverage measured 92.52% of lines and 71.00% of branches.
- Reduced median local administrator dashboard latency from 19.20 to 10.57 ms in a controlled synthetic Redis comparison.


## Revision 3 load evidence
- Validated an authenticated, read-only workload at a peak of 500 virtual users on 100,040 synthetic PostgreSQL tickets. The five-minute local k6 run recorded 127,624 requests, 424.12 requests per second on average, 8.61 ms p95 and zero HTTP failures.
- Tested 250 virtual users in a separate five-minute run with 63,973 requests and 7.20 ms p95. Both experiments shared a laptop with the load generator.

The measurements describe synthetic read workloads. The write test used five virtual users. Do not claim 500 simultaneous ticket mutations, a production service guarantee or 500 real users.


## Revision 4

Implemented versioned ticket claims, paginated incident review and audited recovery for failed notifications. Tested two eligible engineers racing for one ticket against local PostgreSQL.

- Ran 1,582 synthetic support workflows on a local laptop across four load profiles. Identified notification backlog growth and documented the missed latency objective at 100 virtual users.

## Revision 5 application material

Resume candidate, to use only after personally reviewing and reproducing the relevant work

- Developed a Spring Boot and React service desk with role-scoped ticket ownership, optimistic conflict handling and auditable notification reconciliation.
- Evaluated a deterministic title-matching rule on a separate synthetic set of 40 pairs. F1 increased from 27.6% to 70.6% against the previous rule on those same pairs.

LinkedIn draft

ResolveX explores how an IT team can prevent two engineers from claiming one request and how to review uncertain email delivery after database failure. The local project includes PostgreSQL migrations, browser tests and measured workload comparisons. Its incident suggestions still require human review.

GitHub description

Local IT service desk with weighted routing, incident review, SLA alerts, delivery reconciliation and reproducible synthetic benchmarks.

Hinglish summary

ResolveX mein ticket create karne se lekar engineer assignment, solution verification aur admin reporting tak ka workflow hai. Ismein concurrency aur email recovery ke practical cases ko local tests se check kiya gaya hai.
