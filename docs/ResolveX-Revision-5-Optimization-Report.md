# Revision 5 performance review

5 users PASSED. 25 users PASSED. 50 users FAILED. Higher levels NOT RUN after the escalation gate.

| Target VUs | Requests | Workflows | R4 p95 ms | R5 p95 ms | R5 limit ms | R5 req/s | Peak CPU % | Min free MiB | Busy slots |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 5 | 918 | 64 | 68.29 | 96.41 | 150 | 14.59 | 40.4 | 3519 | 2 |
| 25 | 4181 | 287 | 89.04 | 226.81 | 250 | 65.29 | 43.7 | 3533 | 8 |
| 50 | 6029 | 409 | 267.68 | 612.21 | 400 | 96.68 | 82.8 | 3450 | 8 |

### Where time went

HTTP p95 by operation in milliseconds. A higher p95 is a regression on that workload. The stages retain earlier writes, share a laptop and include login. Each load level was run once. No causal attribution is possible from these cross-revision deltas.

| Endpoint group | 5 VUs | 25 VUs | 50 VUs |
| --- | --- | --- | --- |
| login | 209.85 | 321.36 | 603.16 |
| list | 40.35 | 148.9 | 639.72 |
| create | 328.04 | 478.17 | 782.88 |
| detail | 59.83 | 194.57 | 559.05 |
| accept | 74.02 | 229.82 | 531.35 |
| comment | 64.02 | 178.13 | 477.44 |
| resolve | 169.28 | 218.71 | 582.29 |
| reopen | 155.45 | 529.29 | 523.35 |
| analytics | 74.81 | 189.1 | 737.31 |
| articles | 25.15 | 52.43 | 628.31 |

### Notification delivery

| VUs | R4 peak | R5 peak | Created | Published | Consumed | Failed | Delay p95 ms | Drain s | Left |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 5 | 15 | 3 | 261 | 261 | 261 | 0 | 283.96 | 0.42 | 0 |
| 25 | 801 | 11 | 1179 | 1179 | 1179 | 0 | 794.36 | 0.41 | 0 |
| 50 | 2425 | 433 | 1683 | 1683 | 1683 | 0 | 15737.79 | 0.48 | 0 |

A separate database query measures the time from creation to committed consumption. The reported drain time includes the first polling query. Load accounts suppress outbound email, while the queue and consumer remain active. Check production.json for actual Mailpit delivery. The outbox and broker queue are distinct. A zero final backlog does not prove sustained capacity.

### Three measured trials after warm-up

| Variant | Trial 1 ms | Trial 2 ms | Trial 3 ms | Median ms | Range ms |
| --- | --- | --- | --- | --- | --- |
| direct api | 71.91 | 68.62 | 64.16 | 68.62 | 7.76 |
| cached api | 16.94 | 13.41 | 13.28 | 13.41 | 3.66 |
| inline api | 121.04 | 115.0 | 112.55 | 115.0 | 8.48 |
| queued api | 15.29 | 13.98 | 16.88 | 15.29 | 2.9 |
| inline complete | 130.86 | 122.73 | 121.76 | 122.73 | 9.11 |
| queued complete | 205.13 | 200.54 | 495.46 | 205.13 | 294.92 |

Each dashboard trial uses 18 observations. Mail trials send one synthetic message per variant. The queued API can return earlier while final delivery takes longer. Inspect comparisons5.json. The test database starts with 10,000 deterministic synthetic tickets. R5 uses eight connection slots and a 256 MiB JVM heap. R4 used five slots. Profiles have 15 s ramp-up, 30 s plateau and 15 s ramp-down. The runner checks error rates, latency, memory, CPU and drain before escalation.

### Diagnostic limits

The R4 publisher selected only 25 messages per 2.5-second interval. R5 shortens polling and consolidates routing writes. The workload samples show pool occupancy, host pressure and end-to-end timings. JVM garbage collection, transaction wait attribution and per-query timings were NOT MEASURED during this run. The next diagnostic step is a matched repeat with SQL wait sampling and controlled host load. Historical 100,000-row SQL experiments are retained separately.
