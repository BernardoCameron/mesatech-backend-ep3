# MesaTech Cloud: backend

BFF y microservicios de MesaTech Cloud (EP2, DSY1107). Java 21, Spring Boot 4.1.1, PostgreSQL 16. `ms-catalogo` publica
en RabbitMQ y `ms-solicitudes` consume. Cada microservicio tiene su propia base de datos.

| Módulo | Función | Puerto | Base de datos | RabbitMQ |
|---|---|---|---|---|
| `bff` | Valida el JWT de Microsoft Entra ID y llama a los microservicios | 8080 | no | no |
| `ms-catalogo` | Categorías. Propietario de `catalogo` | 8082 | RDS catálogo | publica en `catalogo.exchange` |
| `ms-solicitudes` | Solicitudes, historial, comentarios y copia local de categorías. Propietario de `solicitudes` | 8081 | RDS solicitudes | consume `solicitudes.catalogo.queue` |

Repos relacionados: `mesatech-web` (front y despliegue del BFF) y `mesatech-rabbit` (broker).

## Requisitos

Docker y Docker Compose v2 (las imágenes compilan con Maven dentro del Dockerfile). Para compilar a mano, Java 21 y
Maven. PostgreSQL 16 y RabbitMQ 4.1. Microsoft Entra ID para el login real.

## Variables de entorno

| Variable | Módulo | Descripción |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | ms-catalogo, ms-solicitudes | Conexión JDBC. En RDS la URL termina en `?sslmode=require` |
| `RABBIT_HOST`, `RABBIT_PORT`, `RABBIT_VHOST` | ms-catalogo, ms-solicitudes | Por defecto puerto 5672 y vhost `mesatech` |
| `RABBIT_USER`, `RABBIT_PASSWORD` | ms-catalogo, ms-solicitudes | `catalogo_publicador` y `solicitudes_consumidor` |
| `AZURE_TENANT_ID`, `AZURE_API_CLIENT_ID` | bff | Issuer y audiencia del JWT |
| `MS_SOLICITUDES_URL`, `MS_CATALOGO_URL` | bff | Direcciones de los microservicios |
| `CORS_ALLOWED_ORIGINS` | bff | Orígenes permitidos del front |

Los `.env.example` no llevan valores reales y los `.env` no se versionan.

## Ejecución local

```bash
cp .env.example .env
docker compose up -d --build
# sin Entra ID, solo en el PC:
docker compose -f docker-compose.yml -f docker-compose.sinauth.yml up -d --build
```

El perfil `sinauth` acepta los encabezados `X-Test-Rol` y `X-Test-Usuario` y no se usa en AWS.

## Despliegue en AWS

Una EC2 por microservicio, cada uno con su RDS exclusiva (PostgreSQL 16, sin acceso público).

| EC2 | Directorio | Base de datos | Script de usuario |
|---|---|---|---|
| `ep2-catalogo` | `deploy/catalogo` | `ep2-rds-catalogo` | `sql/01-usuario-catalogo.sql` |
| `ep2-solicitudes` | `deploy/solicitudes` | `ep2-rds-solicitudes` | `sql/02-usuario-solicitudes.sql` |

```bash
psql "host=<endpoint> dbname=<base> user=<admin> sslmode=require" -v clave='<clave>' -f sql/0X-usuario-<servicio>.sql
cd deploy/<servicio> && cp .env.example .env
docker compose up -d --build
```

El BFF se despliega junto al front, ver `deploy/` en `mesatech-web`.

## Tablas

Las crea cada microservicio al arrancar (Hibernate, `ddl-auto: update`), con el usuario de la aplicación. Los scripts
de `sql/` solo crean ese usuario y sus permisos sobre el esquema `public`.

| Módulo | Tablas |
|---|---|
| ms-catalogo | `catalogo_items`, `revision_prioridad` |
| ms-solicitudes | `solicitudes`, `historial_estados`, `comentarios_solicitud`, `categorias_locales`, `seguimiento_solicitud`, `seguimiento_estado` |

## API del BFF

Todas las rutas requieren el token de Microsoft en `Authorization: Bearer <jwt>`. Sin token responden 401 (lo rechaza el API Gateway) y sin el rol adecuado, 403 (lo rechaza el BFF). Los errores de los microservicios (400, 409, 502) se devuelven tal cual.

Roles: **C** Cliente, **O** Operador, **A** Administrador.

| Método y ruta | Descripción | Roles | Cuerpo de entrada | Respuesta |
|---|---|---|---|---|
| `POST /v1/solicitudes` | Crear solicitud (queda CREADA; el usuario sale del JWT) | C O A | `titulo`, `descripcion`, `categoria`, `prioridad` | 201 |
| `GET /v1/solicitudes/mias` | Solicitudes propias | C O A | | 200 |
| `GET /v2/solicitudes/mias` | Igual que v1, con filtro por estado y `diasAbiertas` | C O A | | 200 |
| `GET /v1/solicitudes/{id}` | Detalle con historial y comentarios | C O A | | 200 |
| `POST /v1/solicitudes/{id}/comentarios` | Comentar | C O A | `texto` (máx. 2000) | 201 |
| `GET /v1/solicitudes` | Todas las solicitudes | O A | | 200 |
| `GET /v1/solicitudes/{id}/historial` | Cambios de estado | O A | | 200 |
| `GET /v1/metricas` | Cantidades y tiempos de respuesta y resolución | O A | | 200 |
| `PATCH /v1/solicitudes/{id}/estado` | Cambiar estado. Resolver exige un comentario con la solución | O A | `estado`, `comentario` (máx. 2000) | 200; 409 si la transición no es válida |
| `POST /v1/categorias` | Crear y publicar una categoría (RabbitMQ) | A | `nombre` (máx. 60) | 201; 502 si RabbitMQ está caído |
| `GET /v1/categorias` | Listar categorías | A | | 200 |
| `POST /v1/categorias/{id}/republicar` | Reenviar una categoría pendiente | A | | 200 |
| `GET /v1/categorias/disponibles` | Categorías ya recibidas por solicitudes | C O A | | 200 |
| `GET /v1/prioridades` | Listar prioridades | A | | 200 |
| `PUT /v1/prioridades/{id}` | Cambiar el nombre (publica `prioridad-cambiada` en Kafka) | A | `nombre` (máx. 60) | 200 |

Estados: `CREADA`, `ASIGNADA`, `EN_PROCESO`, `RESUELTA`, `CERRADA`, `CANCELADA`. Una solicitud no puede pasar a `RESUELTA` sin haber estado `EN_PROCESO`; una transición fuera de la tabla responde 409.

Ejemplo, crear solicitud:

```json
POST /v1/solicitudes
{ "titulo": "Impresora sin red", "descripcion": "No imprime desde el piso 2", "categoria": "Redes", "prioridad": "Alta" }
```

Ejemplo, cambiar estado:

```json
PATCH /v1/solicitudes/{id}/estado
{ "estado": "RESUELTA", "comentario": "Se reinició el equipo y volvió a imprimir" }
```

## Eventos

### RabbitMQ

Exchange `catalogo.exchange` (direct, durable), clave `categoria.creada`, cola `solicitudes.catalogo.queue`, vhost `mesatech`. Detalle en `docs/evento-categoria.md`.

### Kafka (EP3)

Cada tópico tiene 3 particiones y usa como key el id de la entidad. El consumidor valida el DTO y aplica la regla; si es inválido lo manda a `eventos-rechazados` con campo y motivo. Un `eventId` ya procesado se ignora.

| Tópico | Productor | Grupo consumidor | Campos | Resultado |
|---|---|---|---|---|
| `solicitud-creada` | ms-solicitudes | `seguimiento-creada` | `eventId`, `solicitudId`, `fechaEvento`, `prioridad`, `categoria` | `PREFERENTE` si la prioridad es Alta, si no `NORMAL` |
| `solicitud-estado` | ms-solicitudes | `seguimiento-estado` | `eventId`, `solicitudId`, `fechaEvento`, `estadoAnterior`, `estadoNuevo` | `SALE_DE_ATENCION` si pasa a RESUELTA o CERRADA, si no `CONTINUA_EN_SEGUIMIENTO` |
| `prioridad-cambiada` | ms-catalogo | `revision-prioridad` | `eventId`, `prioridadId`, `fechaEvento`, `nombreAnterior`, `nombreNuevo` | `CORRECCION_FORMATO` si solo cambian mayúsculas o espacios, si no `REQUIERE_REVISION` |

Ejemplo, evento `solicitud-estado`:

```json
{ "eventId": "a2000000-0000-4000-8000-000000000001", "solicitudId": "aaaaaaaa-0000-4000-8000-000000000001",
  "fechaEvento": "2026-11-20T10:05:00Z", "estadoAnterior": "EN_PROCESO", "estadoNuevo": "RESUELTA" }
```

Ejemplos válidos e inválidos de los tres tópicos, en `eventos/` del repositorio `mesatech-kafka`.

## Operación y recuperación

Orden de arranque: RDS, RabbitMQ, `ms-catalogo` y `ms-solicitudes`, BFF y front. Detención en orden inverso con
`docker compose stop`.

- RabbitMQ caído: `POST /v1/categorias` responde 502 y la categoría queda pendiente; se reenvía con `republicar`.
- `ms-solicitudes` caído: los mensajes quedan en la cola y se procesan al volver.
- Si se recrea un usuario de RabbitMQ, reiniciar el microservicio correspondiente.

## Versión

Último commit de `main`.
