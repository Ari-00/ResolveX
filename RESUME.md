# ResolveX R5
Read docs/REVISION-5-STATUS.md and the newest entries below. Continue in outputs/ResolveX. Keep the R4 archives and Git history intact. No push. R5 reports are pending until the final verification entry. Use python scripts/reporting/package.py --checkpoint.

# ResolveX R4 • Resume here
Open the last entry in PROGRESS.md first. Read PLAN.md, docs/ACCEPTANCE.md and the two prompts beside the project. This directory is the working source of truth. Do not extract the R3 release over it. The previous ZIP passed its 195-file integrity check, SHA256 fb8b069745381c46d341386c20014ff65ca6673f9acb1f0bb7d690654522f53e. Keep it as the fallback. Use a different filename for R4. Never copy .env into any archive.

After a reset inspect the actual files and the last logs in ../../work/r4*. Check live RAM, CPU, disk, listening ports and Docker projects. Resume the first unfinished group with its verification. Do not assume a running process finished successfully. All runtime tests must use unique disposable projects, never the demo volume. Record milestones via python scripts/testing/checkpoint.py "what changed, tests and next action". Label earlier metrics historical. Keep one-line Hinglish progress updates.

## R4 handoff

The API and UI changes live in this folder. The old archive is immutable. Use the last PROGRESS.md entry and docs/ACCEPTANCE.md to resume. The mixed run has finished. Do not automatically repeat stress runs. Investigate outbox throughput and the 100-user latency miss first. Compare on disposable data with the same conditions. The workload appendix lists gates separately from functional checks.

After any change to documentation or evidence rebuild the ZIP with python scripts/reporting/package.py and rerun python scripts/reporting/verify_bundle.py. Reports require python scripts/reporting/report.py then scripts/reporting/render.ps1 on Windows with Word. The final archive is ../ResolveX-Revision-4.zip. Earlier checkpoint reports can be stale. Keep local .env private.

Last verified R4 milestone covered 198 passing functional checks, 16 pages and the 246-file release. Remaining partial phases are 1, 2, 7, 11, 15, 16 and 17. Follow the acceptance matrix. The 100-user workflow test missed the p95 gate despite zero request errors. Outbox drain, repeated benchmarks, browser coverage and controller separation are open. Do not count earlier failed attempts twice.

- 2026-12-20T14:47:48+05:30 | 1/8 R4 matched 246 archive files. Git fb1c39b clean with sanitized evidence. Next optimize Delivery, Automation and Desk, run Maven verify. See ../ResolveX-R5-Master.md.

- 2026-12-20T14:52:14+05:30 | Group 2 implemented. Maven 39 passed. Rollback one copy and review acknowledgement passed. R5 UI and isolated suite in progress. Next run Fifth.java then RX_LADDER=1 isolated.py with RX_K6 absolute path, reports and local commit.

- 2026-12-20T14:56:09+05:30 | Group 3 and local regression: UI 16 passed, 107 isolated checks passed. Keyboard, six widths and Chrome/Edge axe included. Lessons and 75 Q&A written. Check next work/r5ladder.log, r5image.log and r5panel.log before packaging.

- 2026-12-20T15:01:16+05:30 | 40 new test pairs R4 27.6 F1 R5 70.6. Ladder 5 and 25 passed, 50 failed at 612.21 ms. All 3123 notices drained, 100 SKIPPED. Do not escalate. Next confirm image and dashboard runs, sanitize evidence, render PDF and verify ZIP. No push.

- 2026-12-20T15:04:45+05:30 | R5 local release verified. 296 files, 215 checks, 17 pages. See docs/ResolveX-Revision-5-Pending-Work.md for eight partial phases. Next profile 50-user latency and database waits before any escalation. Keep remote R4 unchanged. Repack after this ledger entry and verify via python scripts/reporting/verify_bundle.py.
