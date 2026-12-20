param([ValidateSet('mixed','arrival')]$Mode='mixed',$K6='k6')
$env:DEMO_PASSWORD=((Get-Content .env | Where-Object {$_ -like 'DEMO_PASSWORD=*'}) -split '=',2)[1]
$env:MODE=$Mode
try {
 & $K6 run --quiet --no-usage-report --summary-export "benchmarks/raw-results/$Mode.json" tests/performance/workflows.js
} finally { Remove-Item Env:DEMO_PASSWORD;Remove-Item Env:MODE }
