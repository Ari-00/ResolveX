# ASSIGNMENT ALGORITHM

Automation.route restricts candidates to engineers in the department. Rules.choose removes unavailable people and those with 20 unresolved tickets. Score = 40 × category match + 30 × (1 − load / 20) + 20 for availability + 10 × historical SLA compliance. Missing history contributes five points. Ties favor lower load then email. Empty pools leave the ticket OPEN for an administrator. These are initial values. In Team, administrators can adjust the four percentages. RoutingService saves them with a JPA version and rejects stale edits. Category match covers the primary skill and any added engineer_skills rows.

RulesTest.simulate assigns the same 60 synthetic jobs to four people with two skills. It intentionally skews demand 2 to 1. Better matching can produce less even workloads. Results are in the test report.


## Revision 4

Routing history records individual candidate scores privately. Open offers require an available engineer from the same department with a matching primary or secondary skill and fewer than 20 unresolved tickets. Claim checks the version again. An unavailable or full former owner cannot force a reopen beyond capacity.
