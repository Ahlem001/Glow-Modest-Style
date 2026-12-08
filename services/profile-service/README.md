# Profile Service

## Responsabilité
Gestion des profils, comptes et partenaires ; émission des JWT.

| Élément | Valeur |
|---|---|
| Protocole et port | REST 8081 |
| Stockage | profile_db |
| Nom Compose | `profile-service` |

## Contrat et opérations
`/api/auth/login`, `/api/auth/register`, `/api/auth/me`, `/api/profiles/{id}` ; accès public Gateway `/api/v1/auth/...`.

## Dépendances et configuration
PostgreSQL ; secret JWT et ADMIN_* ; bootstrap des trois partenaires.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build profile-service
docker compose logs --tail=80 profile-service
mvn -f services/profile-service/pom.xml verify
```
Tests de sécurité et d’intégration PostgreSQL (Testcontainers). Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.
