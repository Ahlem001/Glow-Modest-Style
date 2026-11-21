# =====================================================================
# Profile Service - Dockerfile multi-stage
# Glow & Modest Style - Amina
# Build context : services/profile-service
# =====================================================================

# ---------- Stage 1 : Build (Maven + Java 17) ----------
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

# Mise en cache des dépendances Maven
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true

# Copie du code source
COPY src ./src

# Compilation et packaging (avec exécution des tests unitaires par défaut)
ARG SKIP_TESTS=false
RUN mvn -B clean package -DskipTests=${SKIP_TESTS}

# ---------- Stage 2 : Runtime léger (JRE 17) ----------
FROM eclipse-temurin:17-jre-alpine AS runtime

# Ajout de curl pour le healthcheck
RUN apk add --no-cache curl

# Utilisateur non-root pour la sécurité
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app

# Copie du JAR produit depuis l'étape de build
COPY --from=build /app/target/*.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser

# Variables d'environnement par défaut alignées avec docker-compose
ENV SERVER_PORT=8081 \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE 8081

# Healthcheck Actuator
HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
  CMD curl -fs http://localhost:${SERVER_PORT}/actuator/health || exit 1

# Démarrage du microservice
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
