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

## Endpoints (todos requieren `Authorization: Bearer <token>`)

Swagger UI: **`http://localhost:8082/swagger-ui.html`**. Arquitectura interna: [ARQUITECTURA.md](ARQUITECTURA.md).

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| GET | `/api/compras?estado=PROCESADA&idUsuario=3&page=0&size=20&sort=fechaCompra,desc` | JWT (USER: solo las propias; el filtro `idUsuario` lo usa ADMIN) | `200` página `{ content, page }` |
| GET | `/api/compras/{id}` | dueño, ADMIN o SERVICE | `200` · 403 · 404 |
| POST | `/api/compras` `{ "idVideojuego": 10, "montoTotal": 19990 }` | JWT | `201 Created` + `Location` (estado `PENDIENTE`) · 400 · 403 · 404 · 503 |
| PATCH | `/api/compras/{id}/estado` `{ "estado": "PROCESADA" }` | SERVICE (Lambda) o ADMIN | `200` · 404 · 409 si ya tiene estado final |

`idUsuario` es opcional en el POST: si no se envía se toma del claim `uid` del token. Un USER no puede comprar
a nombre de otro (403); si el usuario no existe en ms-usuarios → 404; si ms-usuarios no responde → 503.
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
  -H 'Content-Type: application/json' -d '{"idVideojuego":10,"montoTotal":19990}'
```

## CI/CD

`.github/workflows/ci-cd.yml`: **build + test → imagen Docker (Docker Hub + Trivy) → provisión de SQS + DLQ con AWS CLI → rolling update en Docker Swarm → smoke test**.
Secrets: `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`, `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY`, `ADMIN_PASSWORD`,
`AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN`.
