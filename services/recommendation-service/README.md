# Recommendation Service (gRPC)

- gRPC : port 9090 (`GRPC_PORT`) - RPC `RankProducts` (unaire) et `StreamRecommendations` (streaming)
- HTTP : port 8080 (`HTTP_PORT`) - Actuator `/actuator/health`
- Contrat : `contracts/grpc/recommendation/v1/recommendation.proto` (copie dans `src/main/proto/`)
- Stockage : PostgreSQL independant (`recommendation_db`), configure avec `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` et `SPRING_DATASOURCE_PASSWORD`.
- Au premier demarrage, 7 produits de demonstration sont inseres si la table est vide. Les produits sont ensuite lus depuis PostgreSQL, pas depuis une liste en memoire.

## Regles de scoring
| Critere | Points |
|---|---|
| Style identique | +40 |
| Chaque couleur preferee | +15 (max 30) |
| Occasion dans les tags | +25 |
| Prix dans le budget | +20 (hors budget : exclu des principaux, peut devenir alternative) |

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
