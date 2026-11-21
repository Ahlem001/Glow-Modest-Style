# API Gateway – tests de routage avec mocks

Ces scripts Python simulent temporairement les microservices pour tester les routes de l'API Gateway.

## Ports

- API Gateway : `8087`
- Profile mock : `8081`
- Catalog mock : `8082`
- Favorites mock : `8083`
- Planner mock : `8084`
- Recommendation mock : `8085`
- Partner Store mock : `8086`

## Important : mocks et vrais services

Le dépôt contient maintenant les vrais microservices Catalog (Mariem) et Favorites & Feedback (Hadil), sur les ports `8082` et `8083`.

- Pour tester les vrais services, démarre le projet avec `docker compose up --build` à la racine.
- Pour tester les mocks Python, arrête d'abord les vrais services et la Gateway, puis démarre les mocks et la Gateway séparément.

Ne lance pas les mocks Catalog/Favorites et les vrais services simultanément : les ports sont déjà utilisés.
