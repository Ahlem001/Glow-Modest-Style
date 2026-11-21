# favorites-feedback-service

Projet Spring Boot 3.3.5 / Java 17 – Gestion des favoris et des avis/notes des utilisatrices.

## Démarrer localement
```bash
mvn spring-boot:run
```
Port par défaut : `8083`.

## Documentation API
- Swagger UI : http://localhost:8083/swagger-ui.html
- OpenAPI JSON : http://localhost:8083/v3/api-docs
- H2 console : http://localhost:8083/h2-console

## Docker
```bash
docker build -t favorites-feedback-service .
docker run --rm -p 8083:8083 favorites-feedback-service
```
Les paramètres `SERVER_PORT`, `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` sont externalisables.
