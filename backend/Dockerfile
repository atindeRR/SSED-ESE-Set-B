FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src/ src/
RUN mvn -B -ntp clean package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /src/target/food-api-1.0.0.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=60","-jar","app.jar"]
