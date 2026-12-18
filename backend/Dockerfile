
# Stage 1: Build application
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

# Configure alternate Maven Central mirror
COPY settings.xml /root/.m2/settings.xml

# Copy project files
COPY pom.xml .
COPY src ./src

# Build Spring Boot application
RUN mvn -B -U clean package -DskipTests

# Stage 2: Run application
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/target/food-api-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
