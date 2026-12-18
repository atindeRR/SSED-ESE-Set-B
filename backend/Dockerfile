FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B verify

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S -g 10001 food && adduser -S -u 10001 food -G food
WORKDIR /app
COPY --from=build --chown=food:food /app/target/food-api-1.0.0.jar app.jar
USER food
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
