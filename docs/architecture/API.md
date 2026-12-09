# Routes publiques, contrats et sécurité

Tous les clients passent par Nginx (`3000`) puis API Gateway (`8087`). Les routes versionnées sont :

| Domaine | Gateway | Service direct |
|---|---|---|
| Authentification/comptes | `/api/v1/auth/**` | `/api/auth/**` |
| Profils | `/api/v1/profiles/**` | `/api/profiles/**` |
| Catalogue | `/api/v1/catalog/**` | `/api/v1/**` |
| Favoris/avis | `/api/v1/favorites/**` | identique |
| Planner | `/api/v1/plans/**` | identique |
| Stock/commandes/coupons | `/api/v1/stock`, `/api/v1/partner-store/**` | identique |
| Challenges admin | `/api/v1/admin/challenges/participations` | `/api/admin/challenges/participations` |
| Avantages | `/api/v1/benefits/{userId}` | `/internal/benefits/{userId}` |
| Adaptateurs gRPC | `/api/v1/assistant/**`, `/api/v1/beauty/**`, `/api/v1/challenges/**` | gRPC 9091/9093/9094 |
| SOAP | `/ws`, `/api/partners/**` | `/ws` |

Le catalogue public et l'inscription ne nécessitent pas de JWT. Les autres routes sont protégées par rôle et propriétaire selon le code ; les identifiants numériques de Profile/Favorites diffèrent de `profile-{id}` pour Assistant, Challenges et paiement. Les routes historiques restent compatibles. Les ports techniques sont limités à localhost. Swagger central et sept OpenAPI : [guide](../../contracts/openapi/README.md). Voir [Postman](../../tests/postman/README.md) pour les requêtes concrètes, les erreurs et les scénarios de sécurité.
