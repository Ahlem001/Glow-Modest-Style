# Recommendation Service

- gRPC : port 9090 (`GRPC_PORT`) - RPC `RankProducts` (unaire) et `StreamRecommendations` (streaming)
- HTTP : port 8080 (`HTTP_PORT`) - Actuator `/actuator/health`
- Contrat : `contracts/grpc/recommendation/v1/recommendation.proto` (copie dans `src/main/proto/`)
- Stockage : PostgreSQL independant (`recommendation_db`), configure avec `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` et `SPRING_DATASOURCE_PASSWORD`.
- Au premier demarrage, 7 produits de demonstration sont inseres si la table est vide. Les produits sont ensuite lus depuis PostgreSQL, pas depuis une liste en memoire.
## Responsabilité
Classement des produits et recommendations streaming.

| Élément | Valeur |
|---|---|
| Protocole et port | gRPC 9090, Actuator interne 8080 |
| Stockage | Sans persistance propre |
| Nom Compose | `recommendation-service` |

## Test local
    mvnw.cmd spring-boot:run
    grpcurl -plaintext -d "{\"criteria\":{\"style\":\"casual\",\"colors\":[\"beige\"],\"occasion\":\"quotidien\",\"max_budget\":100}}" localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts

## Lancement Docker depuis la racine du projet

```bash
docker compose up --build -d recommendation-db recommendation-service
docker compose ps
docker compose logs -f recommendation-service
```

Le conteneur `recommendation-db` possede son propre volume `recommendation_data`. Il ne partage pas la base de Catalog, Profile, Planner, Favorites ou Partner Store.
## Contrat et opérations
`glow.recommendation.v1.RecommendationService/RankProducts`, `StreamRecommendations`.

## Dépendances et configuration
Catalog REST ; OpenAI optionnel, fallback scoring Java ; OPENAI_* dans .env.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build recommendation-service
docker compose logs --tail=80 recommendation-service
mvn -f services/recommendation-service/pom.xml verify
```
Tests gRPC, scoring et délais ; grpcurl natif. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.
