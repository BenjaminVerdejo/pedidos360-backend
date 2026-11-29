# Verificacion rapida de la arquitectura para la Evaluacion Final Transversal (DSY1107).
# Uso en PowerShell (desde la raiz del backend, con el stack levantado):
#   docker compose --profile app --profile kafka up -d
#   powershell -ExecutionPolicy Bypass -File scripts\verificar-eft.ps1
function Titulo($t) { Write-Host "`n==== $t ====" -ForegroundColor Cyan }

Titulo "Contenedores (docker compose ps)"
docker compose --profile app --profile kafka ps --format "table {{.Name}}\t{{.Status}}"

Titulo "Cluster RabbitMQ: nodos"
docker compose exec -T rabbitmq1 rabbitmqctl cluster_status

Titulo "RabbitMQ: colas (3 de negocio + 3 DLQ)"
docker compose exec -T rabbitmq1 rabbitmqctl list_queues name messages consumers --quiet

Titulo "RabbitMQ: exchanges del proyecto (topic, direct y DLX)"
docker compose exec -T rabbitmq1 rabbitmqctl list_exchanges name type --quiet | Select-String pedidos

Titulo "Zookeeper: brokers registrados (esperado [1, 2, 3])"
docker compose exec -T zookeeper1 zookeeper-shell zookeeper1:2181 ls /brokers/ids 2>$null | Select-Object -Last 1

Titulo "Kafka: topicos (3 particiones, factor de replicacion 3)"
docker compose exec -T kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos-creados
docker compose exec -T kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic pedidos-estados

Titulo "Kafka: consumer groups"
docker compose exec -T kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --list

Titulo "Salud de los microservicios"
foreach ($p in 8080, 8081, 8082, 8083, 8084) {
  try { $r = Invoke-RestMethod -TimeoutSec 5 "http://localhost:$p/actuator/health"; Write-Host "localhost:$p  $($r.status)" }
  catch { Write-Host "localhost:$p  sin respuesta" -ForegroundColor Yellow }
}

Titulo "Kafka UI"
Write-Host "http://localhost:8090  (Brokers, Topics, Consumers)"
