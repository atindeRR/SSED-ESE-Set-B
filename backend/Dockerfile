# ---------- Stage 1: build the Spring Boot jar with Maven ----------
# Build stage runs on the build machine's native platform (the jar is platform independent)
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
# Download dependencies first so this layer is cached between source changes
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: small JRE-only runtime image ----------
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build /workspace/target/food-api-1.0.0.jar /app/app.jar
USER app
EXPOSE 8080
# Database settings are injected at runtime: DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
