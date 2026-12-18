# ---------- Stage 1: build (Maven + JDK 17) ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Google mirror (Maven Central ka 429 rate-limit avoid karne ke liye)
COPY settings.xml /tmp/settings.xml
COPY pom.xml .
COPY src ./src
RUN mvn -B -s /tmp/settings.xml clean package -DskipTests

# ---------- Stage 2: runtime (sirf JRE 17) ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN addgroup --system app && adduser --system --ingroup app app
COPY --from=build /build/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
