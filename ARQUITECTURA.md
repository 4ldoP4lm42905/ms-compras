# Arquitectura interna de ms-compras

```
HTTP ──► controller ──► service (interfaz) ──► service.impl ──► repository ──► MySQL
                                   │       │
                                   │       └──► client.UsuarioClient ──(JWT propagado, Eureka lb)──► ms-usuarios
                                   │
                                   └──► ApplicationEventPublisher ──(AFTER_COMMIT)──► messaging.CompraCreadaListener
                                                                                     └──► CompraEventPublisher ──► SQS
```

| Paquete | Responsabilidad |
|---|---|
| `controller` | Solo HTTP: valida DTO, recibe `UsuarioAutenticado`, devuelve 201 + `Location` / página / 200. `@PreAuthorize` para el callback de la Lambda |
| `service` / `service.impl` | Reglas: quién puede ver/comprar qué, validar el usuario en ms-usuarios, guardar, emitir el evento de dominio |
| `model` | Entidad `Compra` con su regla de dominio `cambiarEstado()` (solo PENDIENTE → PROCESADA/RECHAZADA, idempotente). Dinero en `BigDecimal` |
| `repository` | Spring Data con consultas derivadas paginadas (`findByIdUsuarioAndEstado`) |
| `dto` / `mapper` | Contrato de la API (`CompraRequest`, `CompraResponse`) separado de la entidad |
| `client` | Integración con ms-usuarios (traduce 404/403/caída a excepciones del dominio) |
| `messaging` | Evento `CompraCreadaEvent`, listener transaccional y adaptadores de salida: `SqsCompraEventPublisher` (AWS) o `LogCompraEventPublisher` (local), elegido con `@ConditionalOnProperty` |
| `security` | Resource server JWT; `UsuarioAutenticado` + `HandlerMethodArgumentResolver` para inyectar la identidad en los endpoints sin leer claims a mano |
| `config` | `@ConfigurationProperties` tipadas (`AwsProperties`, `UsuariosClientProperties`, `JwtProperties`), `RestClient`, OpenAPI, MVC |
| `exception` | `ProblemDetail` (RFC 9457) para 400/403/404/409/503 |

## Herramientas de Spring aprovechadas

- **`@TransactionalEventListener(AFTER_COMMIT)`**: el mensaje a SQS se envía solo si la compra quedó guardada.
- **`@ConditionalOnProperty`**: el mismo código usa SQS en AWS y un log en local, sin `if`.
- **`HandlerMethodArgumentResolver`** propio: `UsuarioAutenticado usuario` como parámetro de cualquier endpoint.
- **`RestClient`** con timeouts y el `LoadBalancerInterceptor` de Spring Cloud (Eureka).
- **Spring Data** paginación/filtros, **Bean Validation** (`@DecimalMin`, `@Digits`), **ProblemDetail**, **springdoc**, **Actuator**.
