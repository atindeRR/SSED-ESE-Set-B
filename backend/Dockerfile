FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml ./
RUN mvn --batch-mode dependency:go-offline

COPY src/ ./src/
RUN mvn --batch-mode package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/food-api-1.0.0.jar ./food-api-1.0.0.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/food-api-1.0.0.jar"]
