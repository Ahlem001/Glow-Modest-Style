# API Gateway

Spring Cloud Gateway WebFlux, port 8087 local. Routage REST et SOAP, adaptateurs vers Assistant, Beauty Scanner et Challenges gRPC. JWT HS256 et autorisations par rôle/identité ; routage public du catalogue. Le frontend utilise Nginx port 3000. Voir [routes](../docs/architecture/API.md).

Swagger UI : http://localhost:8087/swagger-ui.html ; OpenAPI live `/v3/api-docs`, six instantanés adaptés dans `/openapi/`. Sélectionner Profile pour login, puis Authorize avec token seul. Ne pas rendre les endpoints internes publics en production. Les nouvelles routes REST proxifiées sont documentées dans les instantanés, pas automatiquement découvertes par Springdoc Gateway.

Depuis la racine : `docker compose up -d --build api-gateway`, `mvn -f api-gateway/pom.xml verify`. Voir [Postman](../tests/postman/README.md), [génération des contrats](../contracts/openapi/README.md).

### Client streaming Challenges

`POST /api/v1/challenges/{challengeId}/progress-with-photos` conserve son contrat HTTP multipart et sa réponse JSON. `progressIncrement` doit égaler le nombre de fichiers (1 à 3, défi budget : 1). Le Gateway valide le JWT et le propriétaire, borne le lot, puis envoie un message gRPC par photo via `SubmitPhotos` (AsyncStub), une seule réponse finale. Le flux est interne Gateway → Challenges, pas un streaming HTTP navigateur.
