# ms-compras

Microservicio de **compras de videojuegos**. Valida el JWT, consulta a **ms-usuarios**
(propagando el mismo token) y publica cada compra en **AWS SQS**, donde la función
**Lambda `procesar-compras`** la procesa de forma asíncrona.

| | |
|---|---|
| Puerto | `8082` |
| Base de datos | MySQL `bd_compras` |
| Registro | Eureka (`ms-compras`) |
| Cola | SQS `compras-queue` (DLQ `compras-dlq`) |
| Imagen | `<DOCKERHUB_USERNAME>/ms-compras` |

## Flujo de una compra

```
Cliente ──JWT──► API Gateway ──► ms-compras ──(JWT propagado, Eureka lb)──► ms-usuarios
                                     │ guarda PENDIENTE en bd_compras
                                     ▼
                                 AWS SQS (compras-queue) ──► Lambda procesar-compras
                                                                 │ guarda en DynamoDB
                                                                 ▼
                     PATCH /api/compras/{id}/estado (JWT rol SERVICE) ──► estado PROCESADA
```

## Modelo de datos (bd_compras)

```
┌──────────────────────────┐ 1        N ┌──────────────────────────────┐
│ videojuegos              │────────────│ compras                      │
├──────────────────────────┤            ├──────────────────────────────┤
│ id          PK           │            │ id               PK          │
│ titulo      (unico con   │            │ id_usuario       (ref. lógica a bd_usuarios)
│ plataforma   plataforma) │            │ videojuego_id    FK → videojuegos.id
│ precio      DECIMAL(12,2)│            │ cantidad                     │
│ stock       INT          │            │ precio_unitario  DECIMAL(12,2)│
└──────────────────────────┘            │ monto_total      DECIMAL(12,2)│
                                        │ estado           PENDIENTE|PROCESADA|RECHAZADA
                                        │ fecha_compra / fecha_procesada│
                                        └──────────────────────────────┘
```

- `Videojuego` → `@OneToMany(mappedBy = "videojuego", fetch = LAZY) List<Compra> compras`
- `Compra` → `@ManyToOne(fetch = LAZY, optional = false) @JoinColumn(name = "videojuego_id")` (dueña de la FK)
- `idUsuario` no es una relación JPA: el usuario vive en **otra base de datos** (bd_usuarios). Entre microservicios
  la referencia es por id y se valida por REST (*database per service*).
- Al iniciar, `CatalogoSeeder` carga 5 videojuegos (ids 1 a 5) si la tabla está vacía.

## Endpoints (todos requieren `Authorization: Bearer <token>`)

Swagger UI: **`http://localhost:8082/swagger-ui.html`**. Arquitectura interna: [ARQUITECTURA.md](ARQUITECTURA.md).

### Catálogo `/api/videojuegos` (CRUD)

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| GET | `/api/videojuegos?plataforma=PS5&page=0&size=10&sort=precio,asc` | JWT | `200` página `{ content, page }` |
| GET | `/api/videojuegos/{id}` | JWT | `200` · 404 |
| POST | `/api/videojuegos` `{ "titulo", "plataforma", "precio", "stock" }` | ADMIN | `201 Created` + `Location` · 400 · 409 duplicado |
| PUT | `/api/videojuegos/{id}` | ADMIN | `200` · 400 · 404 · 409 |
| DELETE | `/api/videojuegos/{id}` | ADMIN | `204 No Content` · 404 · 409 si tiene compras |
| GET | `/api/videojuegos/{id}/compras` | ADMIN | `200` compras del videojuego (recorre la relación 1 ── N) |

### Compras `/api/compras`

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| GET | `/api/compras?estado=PROCESADA&idUsuario=3&page=0&size=20` | JWT (USER: solo las propias) | `200` página |
| GET | `/api/compras/{id}` | dueño, ADMIN o SERVICE | `200` · 403 · 404 |
| POST | `/api/compras` `{ "idVideojuego": 1, "cantidad": 2 }` | JWT | `201 Created` + `Location`, estado `PENDIENTE` · 400 · 403 · 404 · 409 sin stock · 503 |
| PATCH | `/api/compras/{id}/estado` `{ "estado": "PROCESADA" }` | SERVICE (Lambda) o ADMIN | `200` · 404 · 409 |

El cliente **no envía precio ni total**: `precioUnitario` se toma del catálogo y `montoTotal = precioUnitario × cantidad`.
El stock se descuenta con `SELECT ... FOR UPDATE` (bloqueo pesimista) para evitar vender de más con compras simultáneas.
Todos los errores usan **ProblemDetail (RFC 9457)**.

## Variables de entorno

| Variable | Defecto | Descripción |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | localhost | MySQL |
| `JWT_SECRET` | valor dev | Mismo secreto que ms-usuarios |
| `USUARIOS_URL` | `http://ms-usuarios:8081` | Con Eureka: nombre lógico balanceado entre réplicas. Sin Eureka: URL directa |
| `AWS_SQS_ENABLED` | `false` | `true` publica en SQS; `false` solo registra el mensaje en el log |
| `AWS_REGION` / `AWS_SQS_QUEUE_NAME` | `us-east-1` / `compras-queue` | Cola destino |
| `EUREKA_ENABLED` / `EUREKA_URL` | `true` | Service discovery |

En EC2 las credenciales AWS **no se configuran**: el SDK las toma del perfil de instancia `LabInstanceProfile`.

## Local

```bash
docker compose up -d --build     # MySQL x2 + ms-usuarios + ms-compras en la red "backend"
TOKEN=$(curl -s -X POST localhost:8081/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@duoc.cl","password":"admin123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -s -X POST localhost:8082/api/compras -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"idVideojuego":1,"cantidad":1}'
```

## CI/CD

`.github/workflows/ci-cd.yml`: **build + test → imagen Docker (Docker Hub + Trivy) → provisión de SQS + DLQ con AWS CLI → rolling update en Docker Swarm → smoke test**.
Secrets: `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`, `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY`, `ADMIN_PASSWORD`,
`AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN`.
