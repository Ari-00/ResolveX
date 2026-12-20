# Security verification | Revision 5

The test scope covers a local production-profile JVM, temporary TLS trust, synthetic users, Mailpit and disposable infrastructure. It excludes external testing, penetration testing and production certification.

| Control | Verification evidence under benchmarks/raw-results |
|---|---|
| Role scope, disabled accounts and private notes | security.json, revision.json, r4.json |
| Account recovery and revocation | recovery.json, revision.json |
| Source throttling and oversized JSON | r4.json |
| Export ownership, date limits and formula protection | r4.json, TEST-rx.RevisionTest.xml |
| TLS, restricted attachments and Windows Defender clean PNG | production.json |
| Competing replay and operator acknowledgment | r4.json, production.json, smtp-window.json |
| Session expiry and application guards | TEST-rx.HardeningTest.xml, backend/src/main/java/rx/LiveUpdates.java for implementation |

The filename r4.json identifies the retained contention suite. Its current rerun is included once. Session expiration code inspection does not substitute for a browser waiting through a complete token lifetime.

## Remaining assurance gaps

The Linux image does not include the Windows scanner. A clean PNG tests integration only. A reverse proxy can combine many clients under one source IP. Validate trusted proxy settings in the target environment. No external repository publication or hosted CI was authorized. Preserve local .env and exclude tokens, raw traces, credentials and host paths from release files.

## Operator checks

Use the deployment guide for environment settings. Keep management ports internal. Confirm incident membership after any stale preview. For uncertain email, verify recipient records independently before acknowledging or approving a resend. Audit reasons must exclude message bodies and secrets.
