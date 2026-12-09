# Beauty Scanner Service

## Responsabilité
Analyse indicative des ingrédients, code-barres et recherche Open Beauty Facts.

| Élément | Valeur |
|---|---|
| Protocole et port | gRPC 9093, Actuator 8093 |
| Stockage | Sans persistance propre |
| Nom Compose | `beauty-scanner-service` |

## Contrat et opérations
`AnalyzeProduct`, `StreamIngredientAnalysis` ; Gateway `/api/v1/beauty/scan` et `/scan/stream`.

## Dépendances et configuration
Open Beauty Facts public, timeout externalisé ; deux codes de démo, INCI local. Les scores ne sont pas médicaux.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build beauty-scanner-service
docker compose logs --tail=80 beauty-scanner-service
mvn -f services/beauty-scanner-service/pom.xml verify
```
Trois nouveaux tests unitaires hors réseau ; gRPC et REST Postman. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.
