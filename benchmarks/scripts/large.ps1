# Start the separate API in a new PowerShell session. Use an unused database name.
docker compose exec -T db createdb -U postgres rx_bench
if($LASTEXITCODE){throw "Use an empty benchmark database"}
$env:DB_URL='jdbc:postgresql://localhost:55438/rx_bench'
$env:SERVER_PORT='18085'
$env:MANAGEMENT_SERVER_PORT='18086'
Set-Location backend
java -Xmx320m -jar target/resolvex-1.0.0.jar
