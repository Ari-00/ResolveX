param($K6="k6")
$env:DEMO_PASSWORD=((Get-Content .env | Where-Object {$_ -like 'DEMO_PASSWORD=*'}) -split '=',2)[1]
try {
 & $K6 run --no-usage-report --quiet --summary-export benchmarks/raw-results/k6.json tests/performance/load.js
} finally {Remove-Item Env:DEMO_PASSWORD}
