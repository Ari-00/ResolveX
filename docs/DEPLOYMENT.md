# DEPLOYMENT

For the local image path, generate .env then run docker compose --profile app up --build. For optional services set RX_EXTRAS=true and add --profile extras. The host Java path uses scripts/testing/extras.ps1. The local compose file is development only.

For deployment use a dedicated database, a restricted DB_USER, external secrets, SPRING_PROFILES_ACTIVE=prod, a fresh 32-byte random JWT_SECRET encoded as 64 hexadecimal digits, DB_URL, DB_PASSWORD and authenticated SMTP with TLS. Provision an initial admin through a controlled migration. Terminate HTTPS at a same-origin proxy. Configure backups and test restores. Exclude demo secrets entirely. The production profile disables the seed and Swagger. It rejects DEMO_PASSWORD, simultaneous dev mode, short DB_PASSWORD values, insecure refresh cookies and the postgres account. Keep .env outside the production working directory. No external deployment was made.


## Revision 4

After backup, test V4 on a copy. Review exhausted events as admin and inspect recipient delivery externally before replay. Enter the recovery reason and refresh after a conflict. A rollback after SMTP acceptance can cause duplicates. Retain the last working artifact and its matching pre-upgrade database backup for recovery. Keep .env local.

The R4 disposable dashboard run evaluated all 11 panel expressions through Grafana against Prometheus. Both scrape targets were healthy. No matching 5xx sample was returned. Treat that as no data. For notification triage, compare rx_delivery_failed with rx_publish_failures_total and inspect outstanding rows. A zero broker queue depth does not imply that the database publisher has caught up.
