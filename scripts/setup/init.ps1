if(Test-Path .env){throw "Keep existing .env"}
'DB_PASSWORD','JWT_SECRET','DEMO_PASSWORD','GRAFANA_PASSWORD','BROKER_PASSWORD' | ForEach-Object {
 $bytes=New-Object byte[] 24
 [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
 "$_=$([BitConverter]::ToString($bytes).Replace('-',''))"
} | Set-Content .env -Encoding ascii
