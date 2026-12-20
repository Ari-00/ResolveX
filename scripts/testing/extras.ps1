$env:RX_EXTRAS="true"
$env:SPRING_DATA_REDIS_PORT="16389"
$env:SPRING_RABBITMQ_PORT="15678"
$env:SPRING_RABBITMQ_USERNAME='rx'
$env:SPRING_RABBITMQ_PASSWORD=((Get-Content .env | Where-Object {$_ -like 'DB_PASSWORD=*'}) -split '=',2)[1]

$broker=Get-Content .env | Where-Object {$_ -like 'BROKER_PASSWORD=?*'}
if($broker){$env:SPRING_RABBITMQ_PASSWORD=($broker -split '=',2)[1]}
