FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -B package

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S food && adduser -S -G food food
WORKDIR /app
COPY --from=build /app/target/food-api-1.0.0.jar app.jar
USER food
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
