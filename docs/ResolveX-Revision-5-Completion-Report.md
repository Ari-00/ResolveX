# ResolveX Revision 5 | Local release review

15 of 23 phases meet the stated local checks. Eight remain partial, including hosted automation in phase 19. See [acceptance](ACCEPTANCE.md) and [open work](ResolveX-Revision-5-Pending-Work.md).

## Verification

215 functional checks passed. These include 39 Java tests, 16 UI tests, 107 isolated checks, 38 production-profile checks, 10 container checks and 5 monitoring checks. Line coverage declined from 93.74% to 93.24%. Branch coverage rose from 74.55% to 74.95%, below the 80% objective. All 11 panel queries executed. No 5xx sample was present.

## Findings

- The three mixed profiles completed 760 workflows and 11,128 HTTP requests with zero HTTP or workflow errors. The 50-user run exceeded the 400 ms target with 612.21 ms p95. All three were slower than R4. A 100-user R5 run was skipped.
- Peak outstanding notifications at 50 users fell from 2,425 to 433 with fewer completed workflows. All 3,123 events across the tested stages were consumed. Consumption p95 reached 15.74 seconds at 50 users. Peak sampled CPU reached 82.8% and the lowest sampled available RAM was 3,450 MiB.
- SMTP reconciliation retained a single received copy after an injected rollback. An incorrect manual retry remains a duplication risk.
- F1 on the same 40 synthetic test pairs increased from 27.6% to 70.6%. Independent data is still needed.

This is a local portfolio release with open performance work. It is unsuitable for a production capacity claim. Review the [optimization analysis](ResolveX-Revision-5-Optimization-Report.md), [security scope](ResolveX-Revision-5-Security-Report.md), [architecture](ResolveX-Revision-5-Architecture-Report.md) and [test report](reports/ResolveX-Test-and-Performance-Report.pdf).
