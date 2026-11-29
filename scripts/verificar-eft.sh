#!/usr/bin/env bash
# Verificacion rapida de la arquitectura para la Evaluacion Final Transversal (DSY1107).
# Uso (desde la raiz del backend, con el stack levantado):
#   docker compose --profile app --profile kafka up -d
#   bash scripts/verificar-eft.sh
set -u
titulo() { printf '\n==== %s ====\n' "$1"; }

titulo "Contenedores (docker compose ps)"
docker compose --profile app --profile kafka ps --format 'table {{.Name}}\t{{.Status}}'

titulo "Cluster RabbitMQ: nodos en ejecucion"
docker compose exec -T rabbitmq1 rabbitmqctl cluster_status --formatter json 2>/dev/null \
  | grep -o '"running_nodes":\[[^]]*\]' || docker compose exec -T rabbitmq1 rabbitmqctl cluster_status

titulo "RabbitMQ: colas (3 de negocio + 3 DLQ)"
docker compose exec -T rabbitmq1 rabbitmqctl list_queues name messages consumers --quiet

titulo "RabbitMQ: exchanges del proyecto (topic, direct y DLX)"
docker compose exec -T rabbitmq1 rabbitmqctl list_exchanges name type --quiet | grep pedidos

titulo "Zookeeper: brokers registrados (esperado [1, 2, 3])"
docker compose exec -T zookeeper1 zookeeper-shell zookeeper1:2181 ls /brokers/ids 2>/dev/null | tail -1

titulo "Kafka: topicos (3 particiones, factor de replicacion 3)"
docker compose exec -T kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe \
  --topic pedidos-creados
docker compose exec -T kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe \
  --topic pedidos-estados

titulo "Kafka: consumer groups"
docker compose exec -T kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --list

titulo "Salud de los microservicios"
for p in 8080 8081 8082 8083 8084; do
  printf 'localhost:%s  ' "$p"
  curl -s -m 5 "http://localhost:$p/actuator/health" || printf 'sin respuesta'
  echo
done

titulo "Kafka UI"
echo "http://localhost:8090  (Brokers, Topics, Consumers)"
