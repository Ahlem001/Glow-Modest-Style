# Catalog Service

## Responsabilité
Catalogue paginé, produits, looks, routines et médias partenaires.

| Élément | Valeur |
|---|---|
| Protocole et port | REST 8082 |
| Stockage | glow_catalog |
| Nom Compose | `catalog-service` |

## Contrat et opérations
`/api/v1/products`, `/api/v1/looks`, `/api/v1/routines`, `/api/v1/media-assets`. Gateway ajoute `/catalog`.

## Dépendances et configuration
Flyway V1–V10, ressources statiques frontend, Profile pour les boutiques.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build catalog-service
docker compose logs --tail=80 catalog-service
mvn -f services/catalog-service/pom.xml verify
```
CRUD, validation et accès partenaire. Contrat Pact provider. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.
