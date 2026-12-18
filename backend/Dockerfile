# Stage 1: Build executable Spring Boot JAR with Maven
FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal non-root JRE runtime
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN apk add --no-cache curl \
    && addgroup -S appgroup \
    && adduser -S appuser -G appgroup

COPY --from=build /app/target/food-api-1.0.0.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0 -XX:+UseContainerSupport"
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
