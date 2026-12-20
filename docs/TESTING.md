# TESTING

Run from the repository root with Docker Desktop, Java 21+, Maven, Chrome, Python 3.12 and Node 24. Use a fresh project database and an isolated Compose project. These tests create data. Avoid pointing any tool at a shared environment.

```powershell
docker compose --profile extras up -d db mail rabbit redis
. ./scripts/testing/extras.ps1
mvn.cmd -f backend/pom.xml clean verify
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend test -- --reporter=json --outputFile=../benchmarks/raw-results/ui.json
npm.cmd --prefix frontend run build
```

Launch the JAR from backend and run Vite from frontend as in the README. For combined coverage add the JVM argument below before -jar. Use only on a local test host. The agent exposes its runtime through local JMX.

```powershell
"-javaagent:$HOME/.m2/repository/org/jacoco/org.jacoco.agent/0.8.13/org.jacoco.agent-0.8.13-runtime.jar=includes=rx.*,jmx=true,destfile=target/jacoco.exec"
```

Once started, from the project root run the seed once. The dashboard captures are inputs to the attachment test. The scripts use Chrome, localhost and the generated .env. If Vite uses a different port, set UI_PORT. Allow two scheduler cycles for SLA checks.

```powershell
python -m pip install playwright python-docx pillow pymupdf psutil
./scripts/seed/run.ps1 small
Get-Content tests/fixtures/sla.sql | docker compose exec -T db psql -U postgres rx
python tests/e2e/verify.py
python tests/e2e/browser.py
Start-Sleep 65
docker compose exec -T db psql -U postgres rx -Atc "select threshold,count(*) from sla_events join tickets on ticket=id where title='Office Wi-Fi unavailable' group by threshold order by threshold" > benchmarks/raw-results/sla.txt
python tests/e2e/security.py
python tests/e2e/extras.py
java scripts/testing/Dump.java <Java-process-ID>
mvn.cmd -f backend/pom.xml jacoco:report
Copy-Item backend/target/site/jacoco/jacoco.csv benchmarks/raw-results
Copy-Item backend/target/surefire-reports/TEST-rx.RulesTest.xml benchmarks/raw-results
```

Review the passed flags in JSON, not just script exit codes. The coverage export combines Maven and JVM observations. The server also handled fixture initialization. Tests use Compose instead of Testcontainers. Build logs and raw files are in benchmarks/raw-results. The report generator targets this Windows run, requires Arial, the saved profile JSONs and resource samples, and uses Word for PDF export.

```powershell
python scripts/reporting/report.py
./scripts/reporting/render.ps1
```

The final run also executed tests/e2e/admin.py and tests/e2e/recovery.py. The latter expects MANAGEMENT_SERVER_PORT=18084 on the API. Include jacoco.xml as well as jacoco.csv in the evidence directory. The XML supplies totals across classes. The coverage snapshot includes all server requests up to the dump. Raw results may contain local paths.

The demo database and load database are independent. To reproduce the largest profile run benchmarks/scripts/large.ps1 from a new terminal after building the JAR. Once the separate server is ready run benchmarks/scripts/high.ps1 from another terminal. In a third terminal run python scripts/testing/monitor.py JAVA_PID high during the test. For the normal profile omit high. The monitor stops k6 under sustained resource pressure. Do not reuse a populated database when reproducing the large seed.

## Revision 2 additions

Run npm run lint in frontend. Run the Testcontainers suite with Docker available and check for skipped tests. Preserve all TEST-rx.*.xml files and both JaCoCo CSV and XML reports. From the project root run python tests/e2e/revision.py and python tests/e2e/accessibility.py against the host API and frontend. The axe checks use local Chrome and Edge. Run the comparisons only in the isolated benchmark profile documented in PERFORMANCE.md.

For Docker verification, enable the app, extras and monitoring profiles with RX_EXTRAS=true. Use the generated Grafana password. Run python tests/e2e/compose.py compose followed by python tests/e2e/compose.py observability. Both write JSON in benchmarks/raw-results. Check the passed flags and the rendered screenshot. The report uses the saved JSON, original benchmark samples and captured screenshots.

## Revision 3 verification

The isolated checks use separate, randomly named Compose projects. They need a working Docker Desktop engine, local postgres:16-alpine, rabbitmq:4.1-alpine, redis:7.4-alpine and axllent/mailpit:v1.24 images, Java 21+, the frontend dependencies, Chrome and Edge. Use a generated .env in the project root and a Python environment with scripts/testing/requirements.txt. No external accounts are needed.

Run these in order from ResolveX in PowerShell. Leave ports 18083, 18084 and 5184 free. The production test launches a temporary HTTPS JVM with a one-day, loopback-only certificate. It uses temporary credentials, a restricted PostgreSQL role and independent broker, database and inbox containers. The test removes its own resources at the end.

```powershell
mvn.cmd -B -f backend/pom.xml clean verify
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run lint
npm.cmd --prefix frontend test -- --reporter=json --outputFile=../benchmarks/raw-results/ui.json
npm.cmd --prefix frontend run build
python tests/e2e/isolated.py
$env:RX_DEFENDER = 'C:\Program Files\Windows Defender\MpCmdRun.exe'
python tests/e2e/production.py
mvn.cmd -B -f backend/pom.xml jacoco:report
Copy-Item backend/target/surefire-reports/TEST-*.xml benchmarks/raw-results
Copy-Item backend/target/site/jacoco/jacoco.csv,backend/target/site/jacoco/jacoco.xml,backend/target/jacoco.exec benchmarks/raw-results
```

Set RX_DEFENDER to the installed Defender platform executable when the legacy binary is unavailable. Without a scanner path, the scanner-specific production checks are not executed. The generated report uses the retained evidence from earlier performance and Docker checks as well. Run scripts/reporting/report.py, scripts/reporting/render.ps1, scripts/reporting/package.py and scripts/reporting/verify_bundle.py in order. Word is required for PDF rendering. Stop if an assertion fails and keep the evidence of that attempt.


## Revision 4

Run python tests/e2e/image_check.py separately for the container build. The production fixture uses a temporary PostgreSQL sequence with explicit USAGE for its disposable application role. This simulates a deferred database error after mail acceptance. The isolated suite also requires PyMuPDF. Check available memory and free test ports before each suite. Never run the fixtures on a working database.

The isolated image test adds five checks to the five CI smoke checks. It uses a temporary Docker project, signs into the built frontend and checks the roster editor, incident rejection and revocation of a live session. The local CI check reads the workflow YAML and inspects the cleanup condition and permissions. It does not emulate a hosted runner. Screenshots from earlier attempts are not available for every failure. Raw browser traces can contain tokens and are excluded from the release.

For dashboard verification, run python tests/e2e/panels.py separately. It derives an isolated Compose file, removes published infrastructure ports and persistent application storage, then provisions Grafana on a temporary loopback address. The simple synthetic traffic is limited to login and profile reads. Query success and the presence of a usable sample are separate observations. The 5xx series may be empty on a clean run.

## Revision 5 run order

Check available RAM, disk, CPU, free loopback ports and Docker first. Run each heavy step alone. From the root use the earlier Java and UI commands, then the production fixture and isolated suite. Regenerate JaCoCo CSV and XML before the performance suite. Preserve the R4 release separately. Run the following in PowerShell after the Java build.

```powershell
javac -cp backend/target/classes -d backend/target/test-classes benchmarks/scripts/Fifth.java
java -cp 'backend/target/classes;backend/target/test-classes' rx.Fifth
$env:RX_K6 = (Get-Command k6).Source
$env:RX_LADDER = '1'
python tests/e2e/isolated.py
Remove-Item Env:RX_LADDER
python tests/e2e/image_check.py
python tests/e2e/panels.py
```

Review the JSON assertions and workload gates. Preserve unmodified raw outputs privately before sanitization. Run python scripts/reporting/sanitize.py, python scripts/reporting/report.py, scripts/reporting/render.ps1, python scripts/reporting/package.py and python scripts/reporting/verify_bundle.py in sequence. Inspect every page after export. Current summary results require the full evidence set. The R4 and R5 perf files are intentionally separate.
