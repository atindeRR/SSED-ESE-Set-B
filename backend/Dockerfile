# Stage 1: Build executable Spring Boot JAR
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests && rm -f target/*-plain.jar

# Stage 2: Minimal container-aware JRE runtime
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache curl \
    && addgroup -S app \
    && adduser -S app -G app
COPY --from=build /app/target/*.jar /app/app.jar
USER app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0 -XX:+UseContainerSupport"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
