#!/usr/bin/env bash
# Compila el frontend para la nube (consume el backend a traves del API Gateway) y lo publica con nginx en el puerto 8085.
# Uso en la EC2: bash scripts/aws/desplegar-frontend.sh https://xxxx.execute-api.us-east-1.amazonaws.com
set -euo pipefail

API_GATEWAY_URL="${1:?Uso: bash desplegar-frontend.sh <URL del API Gateway sin / final>}"
API_GATEWAY_URL="${API_GATEWAY_URL%/}"
FRONTEND_DIR="${FRONTEND_DIR:-$HOME/pedidos360-frontend}"

git -C "$FRONTEND_DIR" pull --ff-only
docker build -t pedidos360/frontend:cloud \
  --build-arg BUILD_CONFIG=production,cloud \
  --build-arg API_GATEWAY_URL="$API_GATEWAY_URL" \
  "$FRONTEND_DIR"

docker rm -f pedidos360-frontend > /dev/null 2>&1 || true
docker run -d --name pedidos360-frontend --restart unless-stopped -p 8085:8080 pedidos360/frontend:cloud

echo "Frontend publicado en la EC2 (puerto 8085) y expuesto por el API Gateway en ${API_GATEWAY_URL}"
