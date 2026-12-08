# Exemples Profile

Port direct 8081 : `POST /api/auth/login`. Via Gateway : `POST /api/v1/auth/login` avec `email` et `password`, puis `GET /api/v1/auth/me` avec JWT Bearer. `GET /api/v1/profiles/{id}` vérifie le propriétaire via Gateway. Voir [Postman](../../../tests/postman/README.md) dossiers 01/03.
