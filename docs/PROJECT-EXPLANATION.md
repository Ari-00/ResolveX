# PROJECT EXPLANATION

## 30 seconds
ResolveX is an IT service desk where employees report problems, engineers work assigned requests and admins coordinate outages. It routes tickets by skill and capacity, tracks deadlines and groups similar reports. I tested it with synthetic users on PostgreSQL.

## One minute
Start with the short summary. Explain how the API checks each record, how a version column prevents stale updates and how a database uniqueness constraint prevents duplicate SLA warnings. Demonstrate a group of VPN reports becoming a suspected incident that requires administrator confirmation.

## Three-minute architecture walkthrough
Spend 45 seconds tracing an employee form through React Hook Form, Axios, JWT authentication and Desk.create. Explain the two identifiers, the request UUID for duplicate submissions and the ticket UUID for records. Spend 45 seconds on priority, department eligibility, scoring and the transaction lock. Describe why scoring alone cannot prevent two workers choosing the same person.

Use the next 45 seconds for the ten-minute correlation window, cosine similarity and distinct reporters. Mention the missed synonym in the synthetic evaluation and why humans confirm the incident. Finish with the database outbox, Redis fallback and verification. A duplicate delivery can be ignored after commit, but SMTP has a crash window. Describe the measured index experiment and its limits.

## Five-minute demonstration
- Minute 1. Sign in as an employee and create a Hardware ticket. Show its number and SLA.
- Minute 2. Open the assigned engineer account in a separate browser profile. Start work and add an internal note. Refresh the employee view.
- Minute 3. Resolve with notes. Reopen from the employee view and explain the seven-day limit.
- Minute 4. Use an admin session to inspect incident links and ticket history from the prepared five-reporter test.
- Minute 5. Export aggregate metrics. Show the report, the concurrency check and the measured SQL plan.

## Engineering trade-offs
The hardest boundary is keeping routing and incident creation consistent. Department and category locks keep assignment and correlation consistent. Investigate contention for high-volume categories. Index gains apply to a narrow query. Redis and email timings are separate experiments. Asynchronous delivery shortened the HTTP request but took longer to finish sending.


## Revision 4

Two engineers may see the same open offer. The first successful claim takes ownership. The second engineer refreshes after a conflict. Before resolving an outage, administrators page through linked tickets and enter a root cause. A changed group needs another review.
