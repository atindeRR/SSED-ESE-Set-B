# Stage 1: Build Spring Boot application using Maven and JDK 17
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy pom.xml first to leverage Docker layer caching
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy source code and build executable JAR
COPY src ./src
RUN mvn -B -DskipTests package

# Stage 2: Minimal JRE 17 runtime image (multi-arch arm64/amd64)
FROM eclipse-temurin:17-jre AS runtime
WORKDIR /app

# Install curl for container healthcheck and create a non-root user
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system appgroup \
    && useradd --system --gid appgroup appuser

COPY --from=build /app/target/*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=25s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8080/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
