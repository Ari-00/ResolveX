param([ValidateSet("small","medium","large")]$ProfileSize="small")
$n=@{small=100;medium=1000;large=10000}[$ProfileSize]
$m=@{small=10;medium=50;large=200}[$ProfileSize]
Get-Content scripts/seed/demo.sql | docker compose exec -T db psql -U postgres rx -v ON_ERROR_STOP=1 -v employees=$n -v engineers=$m -v "tickets=$($n * 10)"
