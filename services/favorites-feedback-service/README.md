# Favorites & Feedback Service

## Responsabilité
Favoris, notes et avis personnels.

| Élément | Valeur |
|---|---|
| Protocole et port | REST 8085 |
| Stockage | favorites_db |
| Nom Compose | `favorites-service` |

## Contrat et opérations
`/api/v1/favorites/users/{userId}`, `POST /api/v1/favorites`, `/api/v1/favorites/feedback`.

## Dépendances et configuration
PostgreSQL et JWT ; ID numérique du client.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build favorites-service
docker compose logs --tail=80 favorites-service
mvn -f services/favorites-feedback-service/pom.xml verify
```
Tests unitaires métier et recette CRUD Postman. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.
