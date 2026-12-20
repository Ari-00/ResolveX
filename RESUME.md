# ResolveX R4 • Resume here
Open the last entry in PROGRESS.md first. Read PLAN.md, docs/ACCEPTANCE.md and the two prompts beside the project. This directory is the working source of truth. Do not extract the R3 release over it. The previous ZIP passed its 195-file integrity check, SHA256 fb8b069745381c46d341386c20014ff65ca6673f9acb1f0bb7d690654522f53e. Keep it as the fallback. Use a different filename for R4. Never copy .env into any archive.

After a reset inspect the actual files and the last logs in ../../work/r4*. Check live RAM, CPU, disk, listening ports and Docker projects. Resume the first unfinished group with its verification. Do not assume a running process finished successfully. All runtime tests must use unique disposable projects, never the demo volume. Record milestones via python scripts/testing/checkpoint.py "what changed, tests and next action". Label earlier metrics historical. Keep one-line Hinglish progress updates.

## R4 handoff

The API and UI changes live in this folder. The old archive is immutable. Use the last PROGRESS.md entry and docs/ACCEPTANCE.md to resume. The mixed run has finished. Do not automatically repeat stress runs. Investigate outbox throughput and the 100-user latency miss first. Compare on disposable data with the same conditions. The workload appendix lists gates separately from functional checks.

After any change to documentation or evidence rebuild the ZIP with python scripts/reporting/package.py and rerun python scripts/reporting/verify_bundle.py. Reports require python scripts/reporting/report.py then scripts/reporting/render.ps1 on Windows with Word. The final archive is ../ResolveX-Revision-4.zip. Earlier checkpoint reports can be stale. Keep local .env private.

Last verified R4 milestone covered 198 passing functional checks, 16 pages and the 246-file release. Remaining partial phases are 1, 2, 7, 11, 15, 16 and 17. Follow the acceptance matrix. The 100-user workflow test missed the p95 gate despite zero request errors. Outbox drain, repeated benchmarks, browser coverage and controller separation are open. Do not count earlier failed attempts twice.
