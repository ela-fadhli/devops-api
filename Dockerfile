# syntax=docker/dockerfile:1

# ---- Build stage: full JDK + Maven wrapper ----
FROM eclipse-temurin:25.0.5_8-jdk AS build
WORKDIR /workspace

# Dependencies first, so this layer is cached until pom.xml changes
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN ./mvnw -B -ntp -q dependency:go-offline

# Then the sources (tests already run in CI)
COPY src/ src/
RUN ./mvnw -B -ntp -q package -DskipTests \
    && cp target/devops-api-*.jar app.jar

# ---- Runtime stage: JRE only, non-root ----
FROM eclipse-temurin:25.0.5_8-jre-alpine

LABEL org.opencontainers.image.title="devops-api" \
      org.opencontainers.image.description="Small tasks REST API (Spring Boot 4, Java 25)" \
      org.opencontainers.image.source="https://github.com/ela-fadhli/devops-api"

# the base image lags behind Alpine security fixes: apply them at build time (Trivy policy, see CI)
RUN apk upgrade --no-cache \
    && addgroup -S -g 10001 app && adduser -S -u 10001 -G app -h /app app
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/app.jar app.jar

USER 10001:10001
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=3s --start-period=30s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
