# ============================================================
# Backend Spring Boot - imagen multi-stage
# ============================================================

# ---------- Etapa 1: compilación ----------
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# Copiar primero el wrapper y la configuración para aprovechar la caché de capas.
COPY gradlew gradlew.bat settings.gradle build.gradle ./
COPY gradle ./gradle
# Normalizar finales de línea y permisos del wrapper (clones en Windows).
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

# Descargar dependencias antes de copiar el código fuente.
RUN ./gradlew dependencies --no-daemon

COPY src ./src

# bootJar no ejecuta las pruebas: el CI las ejecuta por separado.
RUN ./gradlew bootJar --no-daemon

# Copiar únicamente el jar ejecutable (se excluye el *-plain.jar).
RUN set -eux; \
    jar="$(find build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' | head -n 1)"; \
    test -n "$jar"; \
    cp "$jar" /app/app.jar

# ---------- Etapa 2: ejecución ----------
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S app && adduser -S app -G app

WORKDIR /app

COPY --from=build /app/app.jar app.jar

RUN chown app:app app.jar

USER app

EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport"

# Comprobación del endpoint de salud de Spring Boot.
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/api/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
