# ResolveX — ATS-Friendly Resume & Portfolio Content

> Only verified metrics and real implemented engineering work are included. Do not claim real enterprise customers, production traffic, or commercial adoption.

## Technology Stack Line
`Java 21 · Spring Boot 3.5 · PostgreSQL · Flyway · React 19 · TypeScript · Vite · Redis · RabbitMQ · Docker · Prometheus · Grafana · JUnit 5 · Testcontainers · Vitest · k6`

## 2-Bullet Version
- Built **ResolveX**, a full-stack enterprise service desk (Spring Boot 3.5, PostgreSQL, React 19, TypeScript) with role-based access control, weighted auto-routing (40% skill, 30% capacity, 20% availability, 10% SLA performance), transactional outbox notifications via RabbitMQ, and an isolated recruiter live demo mode.
- Diagnosed and resolved a 50-user connection-pool contention bottleneck by decoupling RabbitMQ publisher confirms from PostgreSQL transactions, slimming `Desk.java` into dedicated domain services (`AdminService`, `AttachmentService`, `TicketService`), and verifying changes with Testcontainers, Flyway migrations (`V1–V6`), and automated UI/API tests.

## 3-Bullet Version
- Engineered **ResolveX**, a modular-monolith IT service desk using Java 21, Spring Boot 3.5, PostgreSQL (Flyway V1–V6), React 19, and TypeScript with strict RBAC (`EMPLOYEE`, `ENGINEER`, `ADMIN`), optimistic locking, and idempotent ticket creation.
- Designed reliable async notification delivery using a PostgreSQL outbox table + RabbitMQ with publisher confirms, DLQ quarantine, and an admin reconciliation workflow for uncertain SMTP outcomes; decoupled broker confirm waits from DB locks to prevent HikariCP pool starvation.
- Built a lightweight rule-based incident correlation engine (supporting English/Hinglish normalization, synonyms, stemming, and negation/error-code guards) alongside a real backend-powered recruiter demo featuring 30-minute isolated temporary PostgreSQL workspaces and instant role switching.

## 4-Bullet Version
- Architected **ResolveX**, a full-stack service desk platform (Java 21, Spring Boot 3.5, PostgreSQL, React 19, TypeScript, Redis, RabbitMQ, Docker) covering the complete ticket lifecycle, SLA tracking (75%/90%/100% thresholds), private internal notes, and analytics.
- Implemented atomic weighted ticket routing (`skill`, `remaining capacity`, `availability`, `performance`), advisory locking per department/category, and optimistic version checks to prevent race conditions during concurrent ticket claims and assignments.
- Hardened reliability and observability with a transactional outbox pattern, decoupled RabbitMQ confirm handling, DLQ recovery UI, Prometheus/Grafana monitoring, structured error boundaries, and zero-trust JWT/demo-workspace isolation (`demo_*` tables never touch real records).
- Added a comprehensive verification pipeline spanning JUnit 5, PostgreSQL Testcontainers, Vitest, k6 workload testing (Revision 4: 198 checks, 93.74% line coverage; Revision 5: 215 checks, 93.24% line coverage, 70.6% F1 on 40 synthetic pairs), and a single-service multi-stage Dockerfile for free-tier cloud deployment.

## Short Project Description
ResolveX is a full-stack IT service desk engineered as a modular monolith in Spring Boot 3.5, PostgreSQL, and React 19. It implements explainable weighted ticket routing, SLA escalation tracking, lightweight English/Hinglish incident clustering, transactional outbox messaging with RabbitMQ, and an isolated recruiter live demo with instant Employee/Engineer/Admin role switching.

## Sharing the Private GitHub Repository Safely
- Repository: `https://github.com/Ari-00/ResolveX` (private).
- To share with recruiters/interviewers without making it public: **Settings → Collaborators → Add people** (read-only access) OR share a sanitized source ZIP (`ResolveX-Final-Source-Code.zip`).
