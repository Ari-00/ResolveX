# API

Use /api/v1 on the same origin. POST JSON to auth/login with email and password and the X-Resolve header set to 1. Send the returned token as Bearer authorization. Refresh and logout require the scoped cookie, that same custom header and an empty JSON object.

|Route|Operation|
|---|---|
|GET me|Role and allowed lookups|
|GET tickets|q, page (zero-based), priority, status and due. The 21st row signals another page.|
|POST tickets|Employee sends title, description, category, impact and urgency (1–3) plus UUID Idempotency-Key.|
|GET tickets/{id}|Record, history, file descriptors and permitted next actions|
|POST tickets/{id}|Supply current version and action, optional text and value. Conflicts return 409.|
|POST tickets/{id}/files|Multipart file up to 3 MB. GET the same route with /{file} appended.|
|GET metrics|Inclusive from and to dates|
|GET resources/{kind}|Role-filtered articles, incidents, team, policies, notifications or audit|
|POST resources/{kind}|Name and value plus operation-specific fields. See Desk.manage.|

Swagger UI is available on the development API port under /swagger-ui/index.html. The schema is disabled in prod.

## Revision 2
GET me now includes a profile and administrator-only routing weights. PUT profile takes displayName, dark and alerts. PUT routing requires administrator access, the current version, and four nonnegative integer criteria summing to 100. GET incidents/{id}/history returns the administrator decision timeline. Team writes accept comma-separated additional category names in skills. The primary skill remains a separate value.

A same-origin WebSocket on /api/v1/live accepts the bearer token without the Bearer prefix as the first message. It acknowledges authentication with ready and sends refresh signals after committed ticket activity. Re-fetch through the protected API. No private note bodies travel on the socket. Only the dev plus benchmark profile with extras enables the fixed-recipient timing probe.


## Revision 4

Under /api/v1, GET offers?page=0 returns up to 20 eligible records plus a lookahead. POST offers/{id} accepts version. On 409 refresh the queue. GET incidents/{id}/review?page=0 returns summary and linked rows. Send the current snapshot with the incident decision and supply root cause for resolution. A stale snapshot requires a new review.
 
GET delivery-failures?page=0 is admin-only. POST delivery-failures/{id} requires reason and replays from that list. GET reports/{pdf|csv|tickets}?from=2026-01-01&to=2026-12-31 downloads a role-scoped summary or ticket CSV. Narrow the period if tickets exceed 10,000. An unchanged ticket retry must reuse Idempotency-Key. Reusing the key with changed fields returns conflict.

### Claim example

Read the current version from the eligible offers response. With the authenticated session and X-Resolve header, send this JSON to POST /api/v1/offers/{id} for version 3.

```json
{"version":3}
```

A success returns HTTP 200. An eligible competing request with a stale version gets 409. Refresh the offer list instead of retrying blindly. An employee receives 403 and an out-of-department engineer receives 404.

### Replay example

For a quarantined event with zero prior replays, an administrator can send the following body to POST /api/v1/delivery-failures/{id}.

```json
{"replays":0,"reason":"Mail service restored and delivery log reviewed"}
```

A stale replay returns 409. Re-read the status and audit trail before another action.

## Revision 5 delivery reconciliation

For UNCERTAIN mail, compare the stable notification number with the recipient mailbox or SMTP operator's record. If receipt is established, POST /api/v1/delivery-failures/{id}/acknowledge with reason and current replays. If absence is confirmed, the existing retry endpoint additionally requires confirmedMissing set to true. Leave unresolved uncertainty pending. Both decisions require admin authorization. Stale actions return HTTP 409. Never paste message contents or credentials into the reason.
