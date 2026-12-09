# Planner Service

## Responsabilité
Générer et conserver des plans personnalisés adaptés au profil, au budget et aux stocks.

| Élément | Valeur |
|---|---|
| Protocole et port | REST 8083 |
| Stockage | planner_db |
| Nom Compose | `planner-service` |

## Contrat et opérations
`POST /api/v1/plans/generate` (201), `GET /api/v1/plans/{id}` ; budget 150–10000 DT.

## Dépendances et configuration
REST Profile/Catalog/Challenges, gRPC Recommendation, SOAP Partner Store ; deadlines, retry/backoff et fallback PARTIAL.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build planner-service
docker compose logs --tail=80 planner-service
mvn -f services/planner-service/pom.xml verify
```
Tests de planification et de délais ; démonstration de panne dans Postman. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.

## Palettes de style
Les palettes Signature beige, Pastel layering, Contrastes et Mix & Match sont accessibles à tous les comptes. Le champ historique `exclusiveMode` reste accepté pour compatibilité ; aucun badge ni appel au service Challenges n’est requis pour générer un look.
