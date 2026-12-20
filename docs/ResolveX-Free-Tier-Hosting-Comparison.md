# ResolveX — Free-Tier Hosting Comparison (₹0/month Budget)

> **Important:** Pricing and free-tier terms change frequently. Always re-verify the official pricing page before creating an account. This comparison strictly prioritizes genuinely free options with **₹0/month** spend and no automatic overage charges.

| Provider | Role | Free Tier Summary | Credit Card Required? | Inactivity / Limits | Spring Boot / Docker | Official Docs |
|---|---|---|---|---|---|---|
| **Render** | Web Service (Docker) | 512 MiB RAM, 0.1 CPU free web service | No (for free web service) | Spins down after 15 min idle (30–60s cold start); 750 hrs/month | Yes (Docker) | https://render.com/docs/free |
| **Neon** | Managed PostgreSQL | Permanent free Postgres (~0.5 GiB storage, serverless scale-to-zero) | No | Auto-suspends after inactivity; fast wake; supports JDBC SSL | N/A (DB) | https://neon.tech/docs/introduction/plans |
| **Supabase** | Managed PostgreSQL | Free Postgres (500 MB DB, 2 active projects) | No | Pauses after 7 days inactivity | N/A (DB) | https://supabase.com/pricing |
| **Vercel** | Static Frontend | Generous free hobby tier | No | Static/serverless only; no long-running JVM | No | https://vercel.com/pricing |
| **Cloudflare Pages** | Static Frontend | Unlimited static bandwidth | No | Static/Edge Workers only; no JVM | No | https://pages.cloudflare.com/ |
| **Railway** | Backend / DB | Trial credits only (not permanently free) | Often required | Not suitable for permanent ₹0/month | Yes | https://railway.com/pricing |
| **Koyeb** | Backend (Docker) | Limited free web service (subject to region/quota) | Check current terms | Scales to zero after idle | Yes | https://www.koyeb.com/pricing |
| **Upstash Redis** | Optional Redis | Free serverless Redis tier (command-capped) | No | Command limits; optional for ResolveX demo profile | N/A (Cache) | https://upstash.com/pricing |

## Recommended Zero-Cost Architecture for ResolveX

```text
Public HTTPS URL (Render Free Web Service, single Docker container)
   ├── Embedded React + TypeScript SPA (static assets compiled into JAR)
   ├── Spring Boot 3.5 REST API (profile: demo, -Xmx288m, HikariCP pool=4)
   └── Neon Free PostgreSQL (TLS JDBC, Flyway V1–V6, isolated demo_* tables)
```

### Why Single-Service + Neon PostgreSQL?
1. **Zero CORS complexity** — frontend and `/api/v1/**` share the same HTTPS origin.
2. **Permanent free DB** — Neon's free Postgres does not expire after 30 days (unlike Render's temporary free Postgres).
3. **Fits inside 512 MiB RAM** — `application-demo.properties` disables Redis, RabbitMQ, and external SMTP while preserving real REST APIs, real PostgreSQL transactions, weighted routing, SLA tracking, and isolated demo workspaces.
4. **Full local stack preserved** — `compose.yaml` keeps PostgreSQL, Redis, RabbitMQ, Mailpit, Prometheus, and Grafana for local engineering and interview demos.

### Trade-offs & Honest Limitations
- Cold start takes ~30–60 seconds after 15 minutes of inactivity on Render free tier.
- External email delivery (SMTP) and RabbitMQ outbox dispatch are disabled in `demo` profile (`rx.extras=false`) to stay within ₹0/month.
- Public file uploads are disabled in Demo Mode to avoid unmonitored storage abuse.
- Existing fallback browser demo (`https://resolvex-ari-demo.meshedseal128.chatgpt.site`) stays preserved until the live full-stack deployment is independently verified.
