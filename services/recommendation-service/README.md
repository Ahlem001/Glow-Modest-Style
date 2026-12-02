# Recommendation Service (gRPC)

- gRPC : port 9090 (`GRPC_PORT`) - RPC `RankProducts` (unaire) et `StreamRecommendations` (streaming)
- HTTP : port 8080 (`HTTP_PORT`) - Actuator `/actuator/health`
- Contrat : `contracts/grpc/recommendation/v1/recommendation.proto` (copie dans `src/main/proto/`)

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
