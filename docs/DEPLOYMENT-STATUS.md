# ResolveX Revision 5.1 — Deployment Status

- **Hosting Budget:** ₹0 / month (strictly zero-cost)
- **Status:** `READY_FOR_DEPLOY` (requires user account OAuth on Render + Neon; no paid card required)
- **Architecture:** Single-service Docker container (React static assets bundled inside Spring Boot 3.5 JAR, profile `demo`, `-Xmx288m`, HikariCP pool 4) + Neon Free PostgreSQL (TLS JDBC).
- **Files Prepared:**
  - `Dockerfile` (multi-stage Node 22 + Maven 3.9 + Temurin 21 JRE Alpine)
  - `render.yaml` (Render Blueprint with auto-generated `JWT_SECRET`)
  - `backend/src/main/resources/application-demo.properties`
  - `backend/src/main/resources/db/migration/V6__r51_perf_and_demo.sql`
  - `docs/ResolveX-Free-Tier-Hosting-Comparison.md`
- **Important JDBC Note:** Neon gives a direct PostgreSQL host/credentials; set `DB_URL` as `jdbc:postgresql://<neon-host>/<db>?sslmode=require`, `DB_USER`, `DB_PASSWORD`, and `SPRING_PROFILES_ACTIVE=demo`.
- **Fallback Demo (Preserved):** `https://resolvex-ari-demo.meshedseal128.chatgpt.site`
- **Private GitHub Repo:** `https://github.com/Ari-00/ResolveX` (branch `revision-5.1`; `main` R4 untouched)
