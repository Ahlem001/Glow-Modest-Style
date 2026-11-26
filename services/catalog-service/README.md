# catalog-service

Projet Spring Boot 3.3.5 / Java 17 – Gestion du catalogue Product : CRUD, recherche et filtres.

## Démarrer localement
```bash
mvn spring-boot:run
```
Port par défaut : `8082`.

## Documentation API
- Swagger UI : http://localhost:8082/swagger-ui.html
- OpenAPI JSON : http://localhost:8082/v3/api-docs
- H2 console : http://localhost:8082/h2-console

## Docker
```bash
docker build -t catalog-service .
docker run --rm -p 8082:8082 catalog-service
```
Les paramètres `SERVER_PORT`, `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` sont externalisables.
