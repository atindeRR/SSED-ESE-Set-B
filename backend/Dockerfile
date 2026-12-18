# Stage 1: Build Spring Boot JAR using Maven and JDK 17
FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Leverage Docker layer caching for Maven dependencies
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Copy application source and build executable JAR
COPY src ./src
RUN mvn -B package -DskipTests

# Stage 2: Minimal JRE 17 runtime image
FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app

# Run as non-root user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /app/target/food-api-*.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
