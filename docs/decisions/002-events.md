# ADR 002 · Accepted
Keep routing, SLA events and incident links transactional. A failed SMTP connection must not block new tickets. A trigger records notification IDs and an optional worker forwards them with publisher confirms. This introduces polling and a duplicate email risk if SMTP succeeds before a transaction fails.
