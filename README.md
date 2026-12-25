# ResolveX

[![Live Demo](https://img.shields.io/badge/Live%20Demo-Visit%20Website-22C55E?style=for-the-badge&logo=googlechrome&logoColor=white)](https://resolvex-ari-demo.meshedseal128.chatgpt.site/)

Try the service desk as an employee, engineer, or administrator. This demo uses sample tickets and keeps changes in the current browser tab.

## Revision 5

[Release review](docs/ResolveX-Revision-5-Completion-Report.md) · [Open issues](docs/ResolveX-Revision-5-Pending-Work.md) · [15 lessons](docs/learning/README.md) · [75 interview questions](docs/ResolveX-Revision-5-Interview-Guide.md)

215 functional checks passed. The 50-user latency gate failed. Read the review before using the results. Older release counts below are historical.

## Revision 4

See the [23-phase review](docs/ACCEPTANCE.md), [current report](docs/reports/ResolveX-Test-and-Performance-Report.md) and [restart notes](RESUME.md). Eligible engineers can claim open tickets. Administrators can review linked records before a shared resolution, replay failed announcements and download scoped reports. Earlier measurements below belong to the releases indicated.

The R4 run passed 198 functional checks with 93.74% backend line and 74.55% branch coverage. The [mixed workload appendix](docs/reports/workload-appendix.csv) records 1,582 completed workflows. The 100-user profile missed its latency criterion. Outstanding notifications reached 4,409. SMTP rollback duplicated a notice in the controlled test. See [performance notes](docs/PERFORMANCE.md) for methodology and limits.

An IT service desk for handling individual requests and coordinating outages. Employees can follow a ticket from creation through reopening. Engineers see assigned work. Administrators review correlated reports and publish a shared resolution without losing the individual conversation.

![Administrator overview](docs/screenshots/desktop.png)

[Mobile overview](docs/screenshots/mobile.png) · [Ticket detail](docs/screenshots/ticket.png) · [Verification report](docs/reports/ResolveX-Test-and-Performance-Report.pdf) · [Full check list](docs/reports/functional-appendix.csv)

## Quick start on Windows

Install Docker Desktop. From a fresh checkout open PowerShell in ResolveX.

```powershell
if (!(Test-Path .env)) { ./scripts/setup/init.ps1 }
docker compose --profile app up --build
```

Open http://127.0.0.1:5183 after API startup. The Compose file also supports a lightweight host workflow. Use **one** path at a time. The full container path requires image downloads. Both host and container startup paths were checked.

### Verified host workflow

Use JDK 21 or newer, Maven, Node 24 and Docker Desktop. Run these from the project root.

```powershell
if (!(Test-Path .env)) { ./scripts/setup/init.ps1 }
docker compose up -d db mail
Set-Location backend
mvn.cmd clean package
java -Xmx384m -jar target/resolvex-1.0.0.jar
```

In a second terminal from the root run

```powershell
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run dev
```

On Linux or macOS run sh scripts/setup/init.sh once and use mvn and npm without the .cmd suffix. Default ports are UI 5183, API 18083, PostgreSQL 55438 and Mailpit inbox 18025.

### Local accounts

Read DEMO_PASSWORD in your local .env. All synthetic accounts share that generated password in development. Never commit .env. The initial password is persisted at first startup. Keep that file while using the same database volume.

|Role|Email|Try this|
|---|---|---|
|Employee|employee@rx.test|Submit a Hardware request and attach a PNG.|
|Engineer|tech@rx.test or engineer@rx.test|Use the assigned account, start work, add a private note and resolve with notes.|
|Admin|admin@rx.test|Review routing, assign work, configure policies and export analytics.|

Use employee2@rx.test through employee5@rx.test with the first employee to submit the same new Network title within ten minutes. Review Incidents as admin. For a new employee, create the account under Team, then use Forgot password and retrieve the code at http://127.0.0.1:18025. Use separate browser profiles for concurrent logins.

### Optional services

For host mode run docker compose --profile extras up -d redis rabbit and dot-source . ./scripts/testing/extras.ps1 in the API terminal before launching Java. For container mode set RX_EXTRAS=true in the shell and include --profile extras with --profile app. The optional --profile monitoring starts Prometheus and Grafana. Set a unique GRAFANA_PASSWORD before launch. Grafana is bound to localhost port 13000. Monitoring expects the container API on its internal management port. Stop containers with docker compose --profile "*" down. Data stays in the named database volume.

## Design

```mermaid
flowchart LR
 React --> Spring
 Spring --> PostgreSQL
 Spring --> Redis
 PostgreSQL --> Outbox --> RabbitMQ --> Mailpit
```

```mermaid
erDiagram
 users ||--o{ tickets : creates
 tickets ||--o{ history : contains
 policies ||--o{ tickets : governs
 incidents o|--o{ tickets : links
 tickets ||--o{ sla_events : tracks
 notifications ||--o| outbox_events : enqueues
```

React, TypeScript, Vite, Tailwind, Lucide, TanStack Query, Axios, React Router, React Hook Form, Zod and Recharts provide the browser interface. Spring Boot uses Spring Security, Spring Data JPA, JDBC, Flyway, PostgreSQL, Redis, AMQP, Micrometer and Actuator. See [architecture](docs/ARCHITECTURE.md), [database](docs/DATABASE.md), [decisions](docs/ENGINEERING-DECISIONS.md), [security](docs/SECURITY.md), [API](docs/API.md) and [deployment](docs/DEPLOYMENT.md).

## Verification and results

Run mvn verify in backend and npm test followed by npm run build in frontend. See [testing](docs/TESTING.md) for the isolated service tests, [performance](docs/PERFORMANCE.md) for definitions and [raw evidence](benchmarks/raw-results) for the observed values.

The local tests exercised concurrent ticket updates, role boundaries, Chrome workflows, Redis invalidation and broker delivery. The synthetic index experiment reduced median execution time for one read from 4.189 ms to 0.092 ms. See the [full report](docs/reports/ResolveX-Test-and-Performance-Report.md) for actual coverage and load profiles.

## Scope

This is a portfolio implementation. Assignment is serialized by department and correlation by category. Team settings support additional skills and configurable weights. Ticket state and queries are concentrated in Desk. The catalog cache is shared only for authenticated lookups. Admin aggregates are separately keyed by user and dates. Correlation uses title tokens and rules. Both Docker images, authenticated Nginx routes, the Grafana dashboard and both Prometheus targets were verified. A separate local HTTPS fixture verified that notifications survive a broker outage. Production hardening, crashes during SMTP acceptance and high-concurrency write capacity still require work. See [progress](PROGRESS.md).

[Interview guide](docs/INTERVIEW-PREPARATION.md) · [Demo walkthrough](docs/PROJECT-EXPLANATION.md) · [Hinglish notes](docs/PROJECT-EXPLANATION-HINGLISH.md) · [Resume material](docs/RESUME-BULLETS.md)

## Latest local run

Revision 3 records 153 passing checks, 92.44% combined JaCoCo line coverage and 73.09% branch coverage. The five-minute closed-loop test reached 500 virtual users and averaged 424.12 HTTP requests/s over 100,040 synthetic tickets. The 127,624 HTTP requests had zero HTTP failures and an 8.61 ms p95. This profile covered reads and authentication only. The original five-minute 100-user authenticated read profile on 100,000 synthetic tickets completed 28,894 requests at 95.89 requests/s, 12.12 ms p95 and zero HTTP failures. Host and generator shared resources. These are local measurements, not a service guarantee.

## Revision 2 verification
The separate arrival-rate run covered 10,065 HTTP requests at 167.75 requests/s across ramp-up, plateau and ramp-down. The mixed run completed 40 workflows in 770 requests with 70.61 ms p95 latency. Both ran on synthetic data and had zero HTTP failures. See [the report](docs/reports/ResolveX-Test-and-Performance-Report.pdf) for instrumentation, limitations and earlier baselines.

[Routing controls](docs/screenshots/routing.png) · [Monitoring](docs/screenshots/monitoring.png)


## Revision 3
The local production profile was tested with a private TLS certificate, separate PostgreSQL credentials, secure refresh cookies, disabled demo seeding and an isolated RabbitMQ outage. The optional Windows Defender scanner accepted a clean PNG. Enable it on a Windows JVM with RX_DEFENDER set to the installed MpCmdRun.exe. The Linux demo image has no native Defender integration. See [security](docs/SECURITY.md), [reproduction steps](docs/TESTING.md) and [stress results](docs/PERFORMANCE.md).

The automated fixture stacks use unique project names and temporary loopback ports. They do not replace an existing demo. The CI workflow was prepared locally without pushing a repository or starting a remote Actions run.
