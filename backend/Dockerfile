FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn --batch-mode package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /build/target/food-api-1.0.0.jar /app/food-api.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/food-api.jar"]
