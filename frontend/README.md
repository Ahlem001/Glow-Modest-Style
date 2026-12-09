# Frontend Web

React/TypeScript/Vite, servi par Nginx (port 3000). Nginx route `/api/` et `/ws` vers Gateway, sert les ressources statiques et fallback SPA. Pages client, ADMIN et PARTNER ; chemins History API sans hash. Les autorisations réelles sont vérifiées par le backend.

Depuis la racine : `docker compose up -d --build frontend`. Site http://localhost:3000. Pour tests hors Docker : `cd frontend && npm ci && npm run test:navigation && npm run build`. Ne pas mettre de clé API dans les variables `VITE_*`. Voir [guide de recette](../tests/postman/README.md).
