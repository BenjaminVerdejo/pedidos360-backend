#!/usr/bin/env bash
# Demuestra que el API Manager valida el JWT antes de llegar al backend.
# Uso: bash scripts/aws/probar-jwt.sh <URL del API Gateway> [token JWT valido]
# La opcion --oauth2-bearer agrega el token como cabecera de autorizacion Bearer.
# El token valido se copia desde el navegador (F12 > Network > una llamada a /api/... > cabecera Authorization).
set -u
URL="${1:?Uso: bash probar-jwt.sh <URL del API Gateway> [token]}"
URL="${URL%/}"
TOKEN="${2:-}"

codigo() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

echo "1) Sin token                -> esperado 401: $(codigo "$URL/api/pedidos")"
echo "2) Token falso              -> esperado 401: $(codigo --oauth2-bearer "token.falso.invalido" "$URL/api/pedidos")"
if [ -n "$TOKEN" ]; then
  echo "3) Token valido de Azure AD -> esperado 200: $(codigo --oauth2-bearer "$TOKEN" "$URL/api/pedidos")"
else
  echo "3) (pasa un token valido como segundo argumento para probar el caso aceptado)"
fi
