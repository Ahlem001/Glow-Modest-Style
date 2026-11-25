# Glow & Modest Style

Plateforme de conseil beauté et mode modeste organisée en microservices.

## Services inclus dans ce dépôt

| Microservice | Responsable | Port | Technologie |
|---|---|---:|---|
| API Gateway | Équipe | 8087 | Spring Cloud Gateway / WebFlux |
| Catalog Service | Mariem Kallel | 8082 | Spring Boot REST, JPA, H2 |
| Favorites & Feedback Service | Hadil Abdelkafi | 8083 | Spring Boot REST, JPA, H2 |

Les autres routes déjà prévues dans l'API Gateway (Profile, Planner, Recommendation et Partner Store) sont conservées. Leurs services ne sont pas ajoutés par cette intégration.

## Structure

```text
Glow-Modest-Style-main/
├── api-gateway/
├── services/
│   ├── catalog-service/
│   └── favorites-feedback-service/
├── tests/
│   └── gateway-mock/
└── docker-compose.yml
```

## Lancement recommandé avec Docker Compose

À la racine du projet :

```bash
docker compose up --build
```

Pour arrêter les conteneurs :

```bash
docker compose down
```

Pour arrêter et supprimer également les volumes H2 (donc les données persistées) :

```bash
docker compose down -v
```

## Lancement séparé avec Maven

Démarrer chaque composant dans un terminal séparé :

```bash
cd services/catalog-service
mvn spring-boot:run
```

```bash
cd services/favorites-feedback-service
mvn spring-boot:run
```

```bash
cd api-gateway
./mvnw spring-boot:run
```

Sous Windows, utiliser `mvnw.cmd spring-boot:run` dans le dossier `api-gateway`.

## Documentation Swagger

- Catalog Service : http://localhost:8082/swagger-ui.html
- Favorites & Feedback : http://localhost:8083/swagger-ui.html

## Tester directement les services

### Catalog – Mariem

- `GET http://localhost:8082/api/v1/products`
- `GET http://localhost:8082/api/v1/products/1`
- `GET http://localhost:8082/api/v1/products/search?category=Hijab&minPrice=10&maxPrice=50`
- `POST http://localhost:8082/api/v1/products`
- `PUT http://localhost:8082/api/v1/products/1`
- `DELETE http://localhost:8082/api/v1/products/1`

### Favorites & Feedback – Hadil

- `GET http://localhost:8083/api/v1/favorites/users/10`
- `POST http://localhost:8083/api/v1/favorites`
- `DELETE http://localhost:8083/api/v1/favorites/users/10/products/25`
- `GET http://localhost:8083/api/v1/favorites/products/25/feedback`
- `GET http://localhost:8083/api/v1/favorites/users/10/feedback`
- `POST http://localhost:8083/api/v1/favorites/feedback`
- `PUT http://localhost:8083/api/v1/favorites/feedback/1`
- `DELETE http://localhost:8083/api/v1/favorites/feedback/1`

## Passer par l'API Gateway

Les routes publiques existantes sont conservées ; la Gateway réécrit les préfixes vers les chemins REST versionnés des deux vrais services :

- Catalog : `http://localhost:8087/api/catalog` → `/api/v1/products`
- Favorites & Feedback : `http://localhost:8087/api/favorites/...` → `/api/v1/favorites/...`

Les URLs des services derrière la Gateway sont configurables par variables d'environnement. Docker Compose utilise les noms DNS des conteneurs (`catalog-service` et `favorites-feedback-service`).

## Données et tests

Chaque service possède sa propre base H2. En lancement Docker, les bases sont persistées dans les volumes `catalog_data` et `favorites_data`. Les tests automatisés se lancent dans chaque dossier de service avec `mvn test`.

Les scripts `tests/gateway-mock/` restent présents pour tester la Gateway avec des mocks. Ne lance pas les mocks Catalog/Favorites en même temps que les vrais services : ils utilisent les mêmes ports 8082 et 8083.

## Versions

Les deux services métier sont alignés sur Spring Boot 3.3.5 et Java 17, conformément aux exigences techniques du sujet. L'API Gateway conserve les versions Maven déjà présentes dans le projet initial.
