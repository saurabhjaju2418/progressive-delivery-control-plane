# syntax=docker/dockerfile:1
# ---- Stage 1: build the jar (Maven + JDK 21). Nothing from this stage ships
# except the finished jar, so the final image stays small. ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline || true
COPY src src
RUN mvn -q -DskipTests package

# ---- Stage 2: run only (JRE 21, non-root user, healthcheck). ----
FROM eclipse-temurin:21-jre
# curl is only for the HEALTHCHECK below; remove apt lists to keep image small.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system --gid 10001 app \
 && useradd --system --uid 10001 --gid app --home-dir /app app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/delivery-control-api-0.2.0.jar app.jar
USER 10001:10001
EXPOSE 8080
# The app is healthy only when Spring Boot says UP (DB included).
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -fsS "http://localhost:${PORT:-8080}/actuator/health" || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
