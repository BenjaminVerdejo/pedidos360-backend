#!/usr/bin/env bash
# Crea el API Manager de Pedidos360 en AWS API Gateway (HTTP API):
#   - JWT authorizer integrado con Azure AD (IDaaS): valida firma, emisor y audiencia del token
#   - rutas /api/** protegidas con el JWT y reenviadas al microservicio que corresponde en la EC2
#   - rutas publicas para el frontend (GET / y GET /{proxy+}), servido por nginx en la EC2
# Uso en AWS CloudShell:
#   curl -fsSLO https://raw.githubusercontent.com/BenjaminVerdejo/pedidos360-backend/main/scripts/aws/crear-api-gateway.sh
#   bash crear-api-gateway.sh <IP publica o DNS de la EC2>
set -euo pipefail

EC2_HOST="${1:?Uso: bash crear-api-gateway.sh <IP publica o DNS de la EC2>}"
TENANT_ID="${TENANT_ID:-015cad58-1396-4898-9f0a-4cb1e1191c38}"
CLIENT_ID="${CLIENT_ID:-82adc866-3948-44f8-993d-5658734ad794}"
NOMBRE="${NOMBRE:-pedidos360-api}"
REGION="${AWS_REGION:-us-east-1}"
ISSUER="https://login.microsoftonline.com/${TENANT_ID}/v2.0"

echo "Creando HTTP API ${NOMBRE} en ${REGION}..."
API_ID=$(aws apigatewayv2 create-api --region "$REGION" --name "$NOMBRE" --protocol-type HTTP \
  --description "API Manager de Pedidos360: valida el JWT de Azure AD y enruta a los microservicios" \
  --query ApiId --output text)

AUTH_ID=$(aws apigatewayv2 create-authorizer --region "$REGION" --api-id "$API_ID" \
  --name azure-ad-jwt --authorizer-type JWT \
  --identity-source '$request.header.Authorization' \
  --jwt-configuration "Audience=${CLIENT_ID},Issuer=${ISSUER}" \
  --query AuthorizerId --output text)
echo "JWT authorizer azure-ad-jwt (issuer ${ISSUER}, audience ${CLIENT_ID})"

integracion() {
  aws apigatewayv2 create-integration --region "$REGION" --api-id "$API_ID" \
    --integration-type HTTP_PROXY --integration-method ANY --integration-uri "$1" \
    --payload-format-version 1.0 --query IntegrationId --output text
}

ruta() {
  local clave="$1" destino="$2" tipo="$3"
  if [ "$tipo" = "jwt" ]; then
    aws apigatewayv2 create-route --region "$REGION" --api-id "$API_ID" --route-key "$clave" \
      --target "integrations/${destino}" --authorization-type JWT --authorizer-id "$AUTH_ID" > /dev/null
  else
    aws apigatewayv2 create-route --region "$REGION" --api-id "$API_ID" --route-key "$clave" \
      --target "integrations/${destino}" > /dev/null
  fi
  printf '  %-28s -> %s (%s)\n' "$clave" "$4" "$tipo"
}

echo "Rutas:"
ruta 'ANY /api/{proxy+}'           "$(integracion "http://${EC2_HOST}:8081/api/{proxy}")"           jwt     "bff-service :8081 (pedidos, catalogo)"
ruta 'ANY /api/admin/{proxy+}'     "$(integracion "http://${EC2_HOST}:8082/api/admin/{proxy}")"     jwt     "rabbit-admin-service :8082"
ruta 'ANY /api/analitica/{proxy+}' "$(integracion "http://${EC2_HOST}:8083/api/analitica/{proxy}")" jwt     "analitica-service :8083"
ruta 'ANY /api/kafka/{proxy+}'     "$(integracion "http://${EC2_HOST}:8084/api/kafka/{proxy}")"     jwt     "kafka-admin-service :8084"
ruta 'GET /{proxy+}'               "$(integracion "http://${EC2_HOST}:8085/{proxy}")"               publica "frontend (nginx) :8085"
ruta 'GET /'                       "$(integracion "http://${EC2_HOST}:8085/")"                      publica "frontend (nginx) :8085"

aws apigatewayv2 create-stage --region "$REGION" --api-id "$API_ID" --stage-name '$default' --auto-deploy > /dev/null

URL="https://${API_ID}.execute-api.${REGION}.amazonaws.com"
echo
echo "API Manager listo: ${URL}"
echo "Siguientes pasos:"
echo "  1. En la EC2: sed -i \"s#^CORS_ALLOWED_ORIGINS=.*#CORS_ALLOWED_ORIGINS=${URL}#\" .env && docker compose --profile app --profile kafka up -d"
echo "  2. En la EC2: bash scripts/aws/desplegar-frontend.sh ${URL}"
echo "  3. En Azure AD (registro de la app > Autenticacion > SPA): agregar ${URL} como URI de redireccion"
echo "  4. Probar la validacion del JWT: bash scripts/aws/probar-jwt.sh ${URL}"
