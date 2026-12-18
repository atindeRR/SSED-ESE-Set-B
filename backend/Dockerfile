FROM eclipse-temurin:17-jre AS build
WORKDIR /app
COPY target/food-api-1.0.0.jar app.jar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
