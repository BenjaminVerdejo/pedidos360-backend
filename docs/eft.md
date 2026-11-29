# Evaluación Final Transversal · DSY1107 Desarrollo Cloud Native I

Este documento indica, para cada indicador de la pauta de la EFT, dónde está implementado en el código y cómo se verifica.

Repositorios:
- Backend: https://github.com/BenjaminVerdejo/pedidos360-backend
- Frontend: https://github.com/BenjaminVerdejo/pedidos360-frontend

## Correspondencia con la pauta

| # | Indicador (ponderación) | Implementación | Cómo se verifica |
|---|---|---|---|
| 1 | Backend completo y sin errores (11%) | 5 microservicios Spring Boot 3.5 / Java 17: `pedidos-service`, `bff-service`, `rabbit-admin-service`, `analitica-service`, `kafka-admin-service` | `mvn -B verify` en cada servicio; pipeline `ci-seguridad.yml` en verde (115 pruebas JUnit) |
| 2 | Frontend completo y sin errores (9%) | Angular 22 (repo frontend): vistas Inicio, Pedidos, Analítica en vivo, RabbitMQ y Kafka | `npm ci && npm run build && npm test` (47 pruebas Vitest) |
| 3 | Frontend integrado con el IDaaS (6%) | MSAL con Azure AD: `src/app/app.config.ts` (MsalGuard, MsalInterceptor y `protectedResourceMap`), `src/app/auth/` | Iniciar sesión con un usuario del tenant; las llamadas llevan `Authorization: Bearer <JWT>` |
| 4 | Backend valida el JWT (6%) | `SecurityConfig` de cada servicio (OAuth2 Resource Server): emisor y audiencia de Azure AD, scope `Pedidos.Access` y rol `Admin` (`security/JwtAuthConverter`) | 401 sin token, 403 sin rol Admin en `/api/admin/**` y `/api/kafka/**` (pruebas `SecurityTests`, `AdminApiTests`, `KafkaAdminApiTests`) |
| 5 | Base de datos cloud (6%) | `pedidos-service`: entidades `model/Pedido`, `model/Cliente`; repositorios `repository/*`; CRUD en `controller/PedidoController` (GET, POST, PATCH, DELETE); conexión por variables `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | En la nube: `RDS_HOST=<endpoint de AWS RDS>` en `.env` (ver "Despliegue en la nube") |
| 6 | Clúster RabbitMQ con docker-compose (8%) | `docker-compose.yml`: `rabbitmq1` y `rabbitmq2` (perfil `app`), `rabbitmq/cluster.conf`, misma Erlang cookie | `rabbitmqctl cluster_status` muestra 2 nodos; consola en :15672 y :15673 |
| 7 | Microservicios producen y consumen en colas (12%) | Productor `messaging/producer/PedidoEventPublisher`; consumidores `messaging/consumer/{notificaciones,tickets,documentos}`; topología en `messaging/config/RabbitConfig` (exchanges topic y direct) | Crear un pedido: el log muestra notificación, ticket y comprobante procesados |
| 8 | DLQ con registro en logs (6%) | Cada cola tiene su DLQ (`*.dlq`) vía DLX; `messaging/consumer/dlq/DeadLetterConsumer` registra cola de origen, motivo y reintentos; ACK manual con `ConfirmadorMensajes` | Log `[DLQ ...] Mensaje no entregado` (prueba `ConfirmadorMensajesTest`, `ServiciosConsumidoresTest`) |
| 9 | Microservicio administrador de RabbitMQ (6%) | `rabbit-admin-service`: `POST/DELETE /api/admin/queues`, `POST/DELETE /api/admin/exchanges`, `POST/DELETE /api/admin/bindings` | Pantalla "RabbitMQ" del frontend o Postman con JWT de Admin |
| 10 | Kafka con 3 Zookeeper y 3 brokers (15%) | `docker-compose.yml` (perfil `kafka`): `zookeeper1-3`, `kafka1-3`, `kafka-init` (crea los tópicos), `kafka-ui` | `zookeeper-shell ... ls /brokers/ids` → `[1, 2, 3]`; Kafka UI en :8090 |
| 11 | Microservicios producen y consumen en tópicos (10%) | Productor `pedidos-service/messaging/kafka/PedidoKafkaProducer`; consumidores `analitica-service/listener/*` (grupos `analitica` y `auditoria`), reintentos y DLT | Crear un pedido: la pantalla "Analítica en vivo" se actualiza sola |
| 12 | Microservicio administrador de Kafka (5%) | `kafka-admin-service`: crear, listar, modificar configuración, aumentar particiones y eliminar tópicos; consumer groups, lag y reset de offsets | Pantalla "Kafka" del frontend o `/api/kafka/topicos` con JWT de Admin |

Detalle de la arquitectura Kafka en [kafka.md](kafka.md).

## Verificación rápida

Con el stack levantado, un solo script revisa contenedores, clúster RabbitMQ, colas y exchanges, brokers registrados en Zookeeper, tópicos, consumer groups y salud de los servicios:

```bash
docker compose --profile app --profile kafka up -d
bash scripts/verificar-eft.sh                                         # Linux / EC2
powershell -ExecutionPolicy Bypass -File scripts\verificar-eft.ps1   # Windows
```

## Despliegue en la nube (AWS EC2 + RDS)

### 1. Base de datos (RDS)
1. RDS → Create database → PostgreSQL, plantilla Free tier o Dev/Test, nombre de base `pedidos360`.
2. Anotar el **endpoint**, el usuario y la contraseña.
3. En el security group de RDS, permitir el puerto 5432 **solo** desde el security group de la instancia EC2.

### 2. Instancia (EC2)
1. Ubuntu 24.04, tipo **t3.large** (8 GB): los 3 Zookeeper, 3 brokers, 2 nodos RabbitMQ y 5 servicios Java no caben en instancias más chicas.
2. Security group de entrada: 22 (SSH, solo desde tu IP), 8080-8084 (APIs), 8090 (Kafka UI), 15672-15673 (consola RabbitMQ). Restringir 8090 y 15672-15673 a tu IP: son consolas de administración.
3. Instalar Docker y clonar el repositorio:
   ```bash
   sudo apt update && sudo apt install -y docker.io docker-compose-v2 git
   sudo usermod -aG docker $USER && newgrp docker
   git clone https://github.com/BenjaminVerdejo/pedidos360-backend && cd pedidos360-backend
   cp .env.example .env && nano .env
   ```
4. En `.env` completar `RABBIT_PASSWORD`, `RABBIT_COOKIE`, `DB_USER`, `DB_PASSWORD` (los de RDS) y además:
   ```
   RDS_HOST=<endpoint de RDS>
   KAFKA_EXTERNAL_HOST=<IP o DNS público de la EC2>
   CORS_ALLOWED_ORIGINS=<URL donde se publica el frontend>
   JPA_DDL_AUTO=update   # solo el primer arranque, para crear las tablas; luego validate
   ```
5. Levantar todo y verificar:
   ```bash
   docker compose --profile app --profile kafka up -d --build
   bash scripts/verificar-eft.sh
   ```

Con `RDS_HOST` definido, `pedidos-service` usa la base de datos cloud; el contenedor `postgres` local queda sin uso.

### 3. Frontend
En el repositorio del frontend, cambiar las URL de `src/app/config.ts` por la IP o el dominio del backend (o la URL del API Manager), agregar ese origen al `connect-src` de la CSP (`src/index.html` y `nginx.conf`) y registrar la URL del frontend como Redirect URI en el registro de la aplicación de Azure AD.
