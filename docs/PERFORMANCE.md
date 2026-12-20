# PERFORMANCE

The k6 script targets literal loopback only. Five users use the five employee demo accounts. Additional users require load accounts from the seed. Requests are authenticated reads of queues, details, metrics and knowledge. A 5% HTTP failure guard ends the test early. Run one profile at a time and watch the host.

```powershell
$env:USERS='5'
./scripts/testing/smoke.ps1
Copy-Item benchmarks/raw-results/k6.json benchmarks/raw-results/smoke.json
Get-Content benchmarks/scripts/index.sql | docker compose exec -T db psql -U postgres rx
```

Use 25 for baseline, 50 for normal and 100 for high. Capture each JSON before the next run. The 250 and 500 profiles need additional accounts and adequate headroom. Do not equate user count with throughput.

## Metric dictionary
Analytics.query filters tickets by role and inclusive creation dates. Total counts rows, open counts null resolution dates and resolved counts populated dates. Priority, category and volume group rows by their respective keys. Open workload groups unresolved rows by engineer. Resolution hours and first response minutes average the respective timestamp minus creation, ignoring missing endpoints. Compliance averages the resolved-on-time indicator among resolved rows. Reopen percentage counts tickets with any Workflow REOPENED history over all tickets. Satisfaction averages recorded ratings. Incident frequency counts distinct linked incidents. Resolution trends group by creation day. Reopening starts a new SLA clock and retains original creation time. Pending user time counts toward deadlines.

The report lists query samples, coverage and HTTP results. There is no verified capacity claim for write-heavy traffic or an arrival rate of 200 requests per second.

## Revision 2 methodology
The original 5 to 100 user results remain historical. Two follow-up profiles ran on a 256 MB heap with optional services off and 100,000 synthetic records before writes. The arrival profile targets 200 listing iterations per second for 40 seconds plus ten-second ramps. Mixed workflows exercise employee creation, queue and detail reads, an engineer accepting work, an employee comment, engineer resolution and analytics and knowledge reads with think times. Each script fixes the destination to localhost port 18085.

After starting the large database and service, run python scripts/testing/metered.py arrival PATH_TO_K6 JAVA_PID then use mixed in place of arrival. These commands watch host utilization and the load generator. They stop when memory or CPU crosses the sustained pressure threshold. Read current snapshots under benchmarks/raw-results.

For comparisons start the demo locally with the dev and benchmark Spring profiles and RX_EXTRAS=true, using the host service ports from scripts/testing/extras.ps1. Run python benchmarks/scripts/compare.py. The script measures admin metrics with and without cache bypass, and times an identical synthetic notification delivered inline or through the outbox. An alternating warm-up plus three trials limits ordering effects. Polling observes a committed consumed marker following SMTP acceptance. This does not measure delivery to a real inbox.

## Stress and stretch profiles
Run scripts/testing/stress.py from the project root with 250 or 500 followed by the path to the k6 executable. Use the isolated rx_bench database prepared by the large seeder, with no existing process on 18085 or 18086. Each run starts and stops its own loopback JVM. Java uses a 256 MiB heap and four JVM-visible processors. The two profiles use 45-second ramps, a 210-second plateau, per-user authentication and randomized think time. The large database includes 40 extra tickets from the earlier mixed-write experiment.

The launcher checks available RAM at startup, halts on critical RAM pressure and also stops on sustained pressure for five consecutive two-second samples. k6 has independent HTTP error and latency cutoffs. The two runs measure read traffic, not simultaneous write throughput. The earlier fixed arrival trial is a different experiment. See the profile summaries and host CSV files for exact observations. In the first stress run the Java launcher was a wrapper, so separate process observations are in stress-jvm.csv. The stretch runner invokes the JDK executable directly.


|Peak virtual users|Tickets before run|HTTP requests|Requests/s|Average ms|p95 ms|p99 ms|HTTP failures|Peak host RAM|
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
|250|100,040|63,973|212.78|3.79|7.20|10.91|0|84.9%|
|500|100,040|127,624|424.12|4.31|8.61|12.93|0|81.1%|

Both five-minute sequences reached the configured peak concurrency. Ramps and authentication are included. These are closed-loop profiles with think time. The independent open-loop test targeted a 200-iteration/s plateau and averaged 167.75 HTTP requests/s including ramps. Lower p95 at higher concurrency across different builds does not establish a causal speedup.


## Revision 4

For a fresh local run, set RX_K6 to the k6 executable and RX_LADDER to 1 for python tests/e2e/isolated.py only. Use the built jar and local development .env. The script applies demo.sql then representative.sql on a disposable database. Each stage shares the preceding writes. The first ramp includes authentication and cache warm-up. A 30-second plateau follows the 15-second ramp. Ramp-down takes 15 seconds. Pause six seconds between levels. Stop escalation on resource pressure, 1% errors or 600 ms aggregate p95. Check mixed4-*.csv and JSON together. Historical read tests are separate.

The mixed profiles use JaCoCo and the local benchmark profile with a temporary Mailpit port. The 5-user k6 run warned about an ignored top-level gracefulRampDown property. Later runs omit the ignored key. Both use the default. All runs use a closed workload. A lack of dropped iterations in this mode cannot demonstrate capacity at a fixed arrival rate.

Each outstanding count includes all unconsumed PostgreSQL outbox events. It differs from RabbitMQ queue depth. The publisher selects up to 25 notices per 2.5-second cycle, so a healthy API can coexist with increasing delivery delays. Consumer delay is the change in timer sum divided by the change in timer count within the samples. It excludes unprocessed rows. Load accounts have email disabled and still exercise publication and consumption. A separate Mailpit test measures actual email. Future tests should measure drain time and first compare smaller polling intervals on a fresh isolated stack.

### Results on the shared Windows laptop

| Target VUs | HTTP | Verified workflows | HTTP p95 ms | Peak outstanding notices | Local gate |
|---:|---:|---:|---:|---:|---|
|5|962|67|68.29|15|PASSED|
|25|4742|327|89.04|801|PASSED|
|50|8120|558|267.68|2425|PASSED|
|100|9476|630|858.41|4409|FAILED on latency|

All 23,300 HTTP requests and 1,582 completed business workflows recorded zero errors. The local 600 ms escalation criterion is stricter than the k6 abort threshold. The 100-user run missed the local criterion. Across sampled intervals, free memory stayed at or above 3,157 MiB and observed CPU peaked at 69.2%. The explicit five-slot connection pool was fully occupied in several samples. The growing outbox means the lower-load HTTP passes alone cannot demonstrate sustained end-to-end delivery capacity.

On the same 10,000-ticket setup the median of three direct dashboard trial medians was 50.15 ms. Cached requests measured 8.31 ms. Queuing email reduced median request time from 103.97 to 7.62 ms while increasing median completion from 110.16 to 2495.34 ms. See comparisons4.json for each trial including warm-up. The SQL and read stress tests in earlier sections belong to previous revisions.


## Revision 5

[Current workload outcomes and limitations](ResolveX-Revision-5-Optimization-Report.md). The escalation thresholds are 150, 250, 400 and 600 ms for 5, 25, 50 and 100 virtual users respectively.
