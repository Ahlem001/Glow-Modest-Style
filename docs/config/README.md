# Configuration du Recommendation Service

Principe : aucune adresse, port ou secret dans le code. `application.yml` lit des variables
d'environnement avec une valeur par defaut : `${NOM_VARIABLE:valeur_par_defaut}`.

| Variable | Defaut | Role |
|---|---|---|
| `GRPC_PORT` | 9090 | Port du serveur gRPC |
| `HTTP_PORT` | 8080 | Port HTTP (Actuator) |
| `CATALOG_URL` | http://localhost:8081 | Adresse du Catalog Service |
| `CATALOG_TIMEOUT_MS` | 2000 | Delai maximal d'un appel au Catalog |
| `LOG_LEVEL` / `APP_LOG_LEVEL` | INFO | Niveaux de logs (stdout) |

## Regles
- `.env` : valeurs reelles, ignore par Git.
- `.env.example` : modele versionne, sans secret.
- Supervision : `GET /actuator/health` sur le port HTTP.
- Logs : uniquement sur stdout (lisibles avec `docker compose logs -f recommendation-service`).
