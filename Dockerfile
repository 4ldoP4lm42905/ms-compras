# syntax=docker/dockerfile:1.7
# =====================================================================
#  ms-compras - imagen multi-stage optimizada
#  1) build:   compila con Maven (cache de dependencias con BuildKit)
#  2) extract: separa el jar en capas (dependencias / aplicacion)
#  3) runtime: JRE Alpine liviana, usuario sin privilegios, healthcheck
# =====================================================================

FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
# Primero solo el pom: si no cambian las dependencias, esta capa se reutiliza
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests \
 && java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination /workspace/extracted

FROM eclipse-temurin:21-jre-alpine AS runtime
LABEL org.opencontainers.image.title="ms-compras" \
      org.opencontainers.image.description="Compras: JWT + productor SQS"
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
# Capas ordenadas de menos a mas cambiantes => builds y pulls mas rapidos
COPY --from=build --chown=spring:spring /workspace/extracted/dependencies/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/application/ ./
USER spring

ENV SERVER_PORT=8082 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"
EXPOSE 8082

HEALTHCHECK --interval=20s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://127.0.0.1:${SERVER_PORT}/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
