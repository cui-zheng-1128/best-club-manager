# syntax=docker/dockerfile:1

# ---- Build stage -------------------------------------------------------------
# Base images are pinned by manifest digest for reproducible, auditable builds.
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /build
COPY pom.xml .
# Warm the dependency cache before copying sources.
RUN mvn -q -DskipTests dependency:go-offline || true
COPY src ./src
RUN mvn -q -DskipTests package

# ---- Runtime stage -----------------------------------------------------------
FROM eclipse-temurin:21-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b
# Run as a non-root user with a numeric UID so Kubernetes can verify runAsNonRoot.
RUN groupadd --gid 10001 app && useradd --uid 10001 --gid app --no-create-home --shell /usr/sbin/nologin app
WORKDIR /app
COPY --from=build /build/target/best-club-manager-0.0.1-SNAPSHOT.jar app.jar
RUN mkdir -p /app/logs && chown -R app:app /app
USER 10001:10001
# The image defaults to the prd sandbox profile; local runs can override it.
ENV SPRING_PROFILES_ACTIVE=prd
# Container-aware heap sizing plus fail-fast behavior on memory exhaustion.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
STOPSIGNAL SIGTERM
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 CMD ["curl", "-fsS", "http://127.0.0.1:8080/actuator/health"]
# JAVA_OPTS lets the hosting platform inject JVM flags without rebuilding the image.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dfile.encoding=UTF-8 -jar app.jar"]
