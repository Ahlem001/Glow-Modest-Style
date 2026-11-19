# ---------- Stage 1 : build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Genere le code gRPC depuis le .proto, lance les tests, construit le JAR
RUN mvn -B -q package

# ---------- Stage 2 : runtime ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home appuser
USER appuser
COPY --from=build /app/target/*.jar app.jar

# Valeurs par defaut, surchargees par docker-compose / .env
ENV GRPC_PORT=9090 \
    HTTP_PORT=8080 \
    CATALOG_URL=http://catalog-service:8080

EXPOSE 9090 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
