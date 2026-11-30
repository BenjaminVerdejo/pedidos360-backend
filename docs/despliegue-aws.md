# Despliegue en AWS: EC2 + RDS + API Gateway (API Manager)

Arquitectura en la nube:

```
Navegador ──https──> API Gateway (HTTP API "pedidos360-api")
                       │  JWT authorizer azure-ad-jwt (valida el token de Azure AD)
                       ├── GET /, GET /{proxy+}        -> EC2 :8085  frontend (nginx)        [público]
                       ├── ANY /api/{proxy+}           -> EC2 :8081  bff-service              [JWT]
                       ├── ANY /api/admin/{proxy+}     -> EC2 :8082  rabbit-admin-service     [JWT]
                       ├── ANY /api/analitica/{proxy+} -> EC2 :8083  analitica-service        [JWT]
                       └── ANY /api/kafka/{proxy+}     -> EC2 :8084  kafka-admin-service      [JWT]
EC2 (docker compose): RabbitMQ x2, Zookeeper x3, Kafka x3, Kafka UI, 5 microservicios, frontend
RDS PostgreSQL "pedidos360-db" <── pedidos-service (RDS_HOST)
```

El frontend y la API quedan bajo la **misma URL https** del API Gateway: Azure AD acepta esa URL como redirect URI (exige https) y el navegador no necesita CORS entre dominios distintos.

Tiempo estimado: 1,5 a 2 horas la primera vez. En AWS Academy, hacerlo en una sola sesión del Learner Lab.

## 1. Instancia EC2

1. EC2 → **Lanzar instancia**.
   - Nombre: `pedidos360-server`
   - AMI: **Ubuntu Server 24.04 LTS**
   - Tipo: **t3.large** (8 GB) para levantar todo. Si solo se permite **t3.small** (2 GB), se usa la **versión reducida**: en la nube corren el clúster RabbitMQ, pedidos-service (con RDS), bff-service, rabbit-admin-service y el frontend; la arquitectura Kafka y Kafka UI se muestran en el equipo local (la pauta pide en la nube docker-compose con "RabbitMQ o Kafka").
   - Par de claves: `vockey` (AWS Academy) o uno nuevo.
   - Almacenamiento: **30 GB** gp3.
   - Red: crear grupo de seguridad `pedidos360-ec2-sg` con estas reglas de entrada:

     | Puerto | Origen | Para qué |
     |---|---|---|
     | 22 | Mi IP | SSH |
     | 8081-8085 | 0.0.0.0/0 | API Gateway llega a los microservicios y al frontend (los servicios validan el JWT igual) |
     | 8090 | Mi IP | Kafka UI |
     | 15672-15673 | Mi IP | Consola de RabbitMQ |

2. Lanzar. Luego **Direcciones IP elásticas → Asignar → Asociar** a `pedidos360-server`: así la IP no cambia si la instancia se reinicia.
3. Conectarse: seleccionar la instancia → **Conectar → EC2 Instance Connect → Conectar**.

## 2. Base de datos RDS

1. RDS → `pedidos360-db` → pestaña **Conectividad y seguridad**: copiar el **punto de enlace** (endpoint).
2. En la pestaña **Configuración**, revisar **Nombre de base de datos**. Si está vacío, usar `DB_NAME=postgres`.
3. Grupo de seguridad `pedidos-rds-sg` → **Editar reglas de entrada** → agregar: PostgreSQL, puerto 5432, origen **`pedidos360-ec2-sg`**. Solo la EC2 puede conectarse a la base de datos.

## 3. Backend en la EC2

```bash
curl -fsSL https://raw.githubusercontent.com/BenjaminVerdejo/pedidos360-backend/main/scripts/aws/instalar-ec2.sh | bash
exit   # volver a conectarse con EC2 Instance Connect
cd ~/pedidos360-backend
cp .env.example .env
nano .env
```

En `.env` completar:

```
RABBIT_USER=admin
RABBIT_PASSWORD=<una clave>
RABBIT_COOKIE=<texto largo cualquiera>
DB_USER=<usuario maestro de RDS>
DB_PASSWORD=<clave maestra de RDS>
DB_NAME=<nombre de la base, o postgres>
RDS_HOST=<punto de enlace de RDS>
JPA_DDL_AUTO=update
KAFKA_EXTERNAL_HOST=<IP elástica>
```

Guardar (Ctrl+O, Enter, Ctrl+X) y levantar:

```bash
# t3.large: todo el sistema
docker compose --profile app --profile kafka up -d --build
# t3.small: versión reducida (compila de a un servicio para no agotar la memoria)
bash scripts/aws/levantar-nube-reducida.sh
```

La primera vez tarda de 10 a 20 minutos (descarga imágenes y compila). Con la versión reducida, `docker compose ps` muestra rabbitmq1, rabbitmq2, postgres, pedidos-service, bff-service y rabbit-admin-service.

## 4. API Manager (API Gateway)

1. En la consola de AWS abrir **CloudShell** (ícono de terminal arriba a la derecha).
2. Ejecutar, con la IP elástica:

```bash
curl -fsSLO https://raw.githubusercontent.com/BenjaminVerdejo/pedidos360-backend/main/scripts/aws/crear-api-gateway.sh
bash crear-api-gateway.sh <IP elástica>
```

3. Copiar la **URL** que imprime al final (`https://xxxx.execute-api.us-east-1.amazonaws.com`).

En la consola de **API Gateway** se ve `pedidos360-api` con sus rutas, las integraciones hacia la EC2 y, en **Autorización**, el authorizer `azure-ad-jwt` adjunto a las rutas `/api/**`.

> Hacerlo a mano en la consola también vale: Crear API → HTTP API → integraciones HTTP con las URL de la tabla de arriba → rutas → Autorización → Crear JWT authorizer (origen `$request.header.Authorization`, emisor `https://login.microsoftonline.com/<TENANT_ID>/v2.0`, audiencia `<CLIENT_ID>`) → adjuntarlo a las rutas `/api/**`.

## 5. CORS y frontend

En la EC2:

```bash
cd ~/pedidos360-backend
sed -i "s#^CORS_ALLOWED_ORIGINS=.*#CORS_ALLOWED_ORIGINS=<URL del API Gateway>#" .env
docker compose --profile app --profile kafka up -d        # t3.large
bash scripts/aws/levantar-nube-reducida.sh                 # t3.small
bash scripts/aws/desplegar-frontend.sh <URL del API Gateway>
```

## 6. Azure AD

Portal de Azure → **Microsoft Entra ID → Registros de aplicaciones → Pedidos360** → **Autenticación** → plataforma **Aplicación de página única** → **Agregar URI**: la URL del API Gateway (sin `/` final) → Guardar.

## 7. Comprobar

1. Abrir la URL del API Gateway en el navegador → Iniciar sesión → Catálogo → comprar.
2. Validación del JWT (CloudShell o la EC2):

```bash
bash scripts/aws/probar-jwt.sh <URL del API Gateway>            # sin token y token falso: 401
bash scripts/aws/probar-jwt.sh <URL del API Gateway> <token>    # token válido: 200
```

El token válido se copia en el navegador: F12 → Network → una llamada a `/api/pedidos` → Headers → `Authorization: Bearer ...` (copiar lo que va después de `Bearer `).

## Qué mostrar en la defensa

| Indicador | Dónde |
|---|---|
| Instancia del API Manager | API Gateway → `pedidos360-api` → Etapas (`$default`, URL de invocación) |
| Rutas hacia el backend | API Gateway → Rutas e Integraciones |
| El frontend consume a través del API Manager | Navegador en la URL del API Gateway, F12 → Network: las llamadas van a `.../api/...` |
| Validación del JWT | Autorización → `azure-ad-jwt` + `probar-jwt.sh` (401, 401, 200) |
| Tenant y usuarios | Entra ID → Usuarios |
| Login OAuth 2.0 / OIDC | Iniciar sesión en la app + token en jwt.ms |
| Despliegue en la nube | EC2 → Instancias (running) + `docker compose ps` en la EC2 |
| RabbitMQ: 2 nodos, 3 colas + DLQ, exchanges | `http://<IP elástica>:15672` → Overview, Queues, Exchanges |
| Kafka UI: 2 tópicos 3×3 | `http://<IP elástica>:8090` → Brokers y Topics (con t3.small: `http://localhost:8090` en el equipo local) |

## Al terminar la sesión del laboratorio

AWS Academy detiene la EC2 y la RDS al cerrar el Learner Lab. Para volver a usarlas: iniciar el lab → EC2 → Iniciar instancia → RDS → Iniciar → en la EC2 `cd ~/pedidos360-backend && docker compose --profile app --profile kafka up -d && docker start pedidos360-frontend`. Con la IP elástica, el API Gateway sigue funcionando sin cambios.
