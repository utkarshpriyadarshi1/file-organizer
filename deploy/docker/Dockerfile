# syntax=docker/dockerfile:1

# ==============================================================================
# Stage 1: Build React + Vite UI
# ==============================================================================
FROM node:20-alpine AS ui-builder
WORKDIR /build/ui

COPY ui/package.json ui/package-lock.json ./
RUN npm ci

COPY ui/ ./
RUN npm run build

# ==============================================================================
# Stage 2: Build Spring Boot Backend (embedding static UI for single-container)
# ==============================================================================
FROM maven:3.9.9-eclipse-temurin-21-alpine AS backend-builder
WORKDIR /build/server

COPY server/pom.xml ./
RUN mvn dependency:go-offline -B

COPY server/src ./src
COPY --from=ui-builder /build/ui/build ./src/main/resources/static
COPY wiki/help ./src/main/resources/static/help
RUN mvn package -DskipTests -B

# ==============================================================================
# Stage 3: Minimal Production Runtime
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Create non-root runtime user and persistent mount directories
RUN addgroup -S fileorg && adduser -S fileorg -G fileorg \
    && mkdir -p /data/reports /data/temp /data/logs /workspace \
    && chown -R fileorg:fileorg /app /data /workspace

COPY --from=backend-builder /build/server/target/file-organizer-*.jar /app/app.jar

ENV PORT=8080 \
    APP_DATA_DIR=/data \
    APP_WORKSPACE_DIR=/workspace \
    APP_DB_PATH=/data/file-organizer.db \
    APP_MAINTENANCE_ENABLED=true \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

USER fileorg
EXPOSE 8080

VOLUME ["/data", "/workspace"]

HEALTHCHECK --interval=30s --timeout=5s --start-period=25s --retries=3 \
    CMD wget -q --spider http://127.0.0.1:${PORT}/api/telemetry/heartbeat || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
