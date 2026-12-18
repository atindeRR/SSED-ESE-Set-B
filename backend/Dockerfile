# Stage 1: Build Spring Boot application
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app

# Configure Google Maven Central mirror to avoid Maven Central 429 rate-limiting
RUN mkdir -p /root/.m2 && printf '%s\n' \
  '<settings><mirrors><mirror>' \
  '<id>google-maven-central</id>' \
  '<name>Google Maven Central</name>' \
  '<url>https://maven-central-asia.storage-download.googleapis.com/maven2</url>' \
  '<mirrorOf>central</mirrorOf>' \
  '</mirror></mirrors></settings>' > /root/.m2/settings.xml

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal JRE runtime
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN groupadd -r appgroup && useradd -r -g appgroup appuser
COPY --from=builder /app/target/food-api-1.0.0.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
