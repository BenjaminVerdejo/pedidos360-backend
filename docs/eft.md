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

## Despliegue en la nube

Guía completa de EC2 + RDS + API Gateway (API Manager con validación del JWT de Azure AD) y qué mostrar en la defensa: [despliegue-aws.md](despliegue-aws.md).
