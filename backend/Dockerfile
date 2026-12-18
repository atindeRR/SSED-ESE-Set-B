FROM scratch AS mvncache
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY --from=mvncache / /root/.m2/repository/
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp -Dmaven.repo.local=/root/.m2/repository -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build --chown=10001:10001 /src/target/food-api-1.0.0.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=60","-XX:ActiveProcessorCount=2","-jar","app.jar"]
