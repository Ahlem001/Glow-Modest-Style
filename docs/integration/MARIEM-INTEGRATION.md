# Contribution Mariem — Catalog Service / Products

Cette archive apporte le socle commun du `catalog-service` et le domaine **Products**.

## Fichiers apportés
- `services/catalog-service/pom.xml` et `CatalogServiceApplication.java` : socle Maven unique du Catalog.
- `product/` : entité, DTO, repository, service et contrôleur REST des produits.
- `db/migration/V1__create_products.sql` : table Products.
- `application.yml` et gestionnaire d'erreurs communs.
- `contracts/openapi/catalog-service.yaml` : contrat canonique complet Products + Looks + Routines (à conserver en un seul exemplaire après fusion).

## Extraction
Extraire le contenu de cette archive **à la racine du dépôt Glow-Modest-Style**.

## Endpoints Products
- `GET/POST /api/v1/products`
- `GET/PUT/DELETE /api/v1/products/{id}`
- Filtres : `q`, `category`, `brand`, `minPrice`, `maxPrice`, `page`, `size`, `sort`.

Le `catalog-service` est un seul microservice partagé : ne pas créer un deuxième projet Maven Catalog pour Tasnime.
