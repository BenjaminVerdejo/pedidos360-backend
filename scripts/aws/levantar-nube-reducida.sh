#!/usr/bin/env bash
# Levanta en una EC2 chica (t3.small) los servicios que se muestran en la nube:
# RabbitMQ x2 (clúster), pedidos-service (con RDS), bff-service y rabbit-admin-service.
# Compila las imagenes de a una para no agotar la memoria.
# Uso (en la EC2, carpeta del backend): bash scripts/aws/levantar-nube-reducida.sh
set -euo pipefail
cd "$(dirname "$0")/../.."

COMPOSE=(docker compose -f docker-compose.yml -f docker-compose.nube.yml)
SERVICIOS=(pedidos-service bff-service rabbit-admin-service)

for s in "${SERVICIOS[@]}"; do
  echo "== Compilando $s"
  "${COMPOSE[@]}" build "$s"
done

"${COMPOSE[@]}" up -d rabbitmq1 rabbitmq2 "${SERVICIOS[@]}"
echo
"${COMPOSE[@]}" ps --format 'table {{.Name}}\t{{.Status}}'
echo
echo "Los servicios Java tardan 1 a 2 minutos en quedar healthy."
echo "Cluster RabbitMQ: docker compose exec rabbitmq1 rabbitmqctl cluster_status"
