param($K6="k6")
Get-Content scripts/seed/demo.sql | docker compose exec -T db psql -U postgres rx_bench -v ON_ERROR_STOP=1 -v employees=10000 -v engineers=200 -v tickets=100000 > benchmarks/raw-results/large-seed.txt
if($LASTEXITCODE){throw "Could not seed"}
docker compose exec -T db psql -U postgres rx_bench -Atc "select count(*) from tickets" > benchmarks/raw-results/high-size.txt
$env:LARGE='1'
$env:USERS='100'
./scripts/testing/smoke.ps1 $K6
Copy-Item benchmarks/raw-results/k6.json benchmarks/raw-results/high.json
