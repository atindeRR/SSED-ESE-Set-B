# Stage 1: Build the Spring Boot application with Maven and Java 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml settings.xml ./
COPY src ./src
RUN mvn -B -s settings.xml -DskipTests package

# Stage 2: Minimal Java 17 JRE runtime
FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S -g 1001 appgroup && adduser -S -u 1001 -G appgroup appuser

COPY --from=build /app/target/*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

USER 1001:1001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
