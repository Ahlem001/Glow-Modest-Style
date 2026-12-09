# Bonus SOA retenus

## JWT
Profile émet des JWT signés HS256 ; Gateway vérifie signature, émetteur, expiration et rôle. Contrôles supplémentaires dans les services, identités `CLIENT`, `ADMIN`, `PARTNER`. Démonstration : dossiers 01 et 03 de [Postman](../tests/postman/README.md) et `mvn -f api-gateway/pom.xml -Dtest=GatewayJwtDecoderTest test`. Les communications internes REST/SOAP/gRPC utilisent le réseau Docker de confiance ; pas d'identité mTLS ou de JWT de service à service. Ne pas exposer les ports directs publiquement.

## Pact
Depuis la racine : `cd tests/pact && npm ci && npm run consumer && npm run provider`. Catalog réel doit être healthy sur 8082, produit 1 présent. Le contrat `pacts/PartnerStore-Catalog.json` est fourni ; le consumer le régénère, le provider le vérifie. Contrat représentatif d'une lecture produit, pas couverture de toutes les API.

## Testcontainers
Docker actif, `mvn -f services/profile-service/pom.xml -Dtest=ProfilePostgresIntegrationTest test`. PostgreSQL éphémère isolé des volumes métier. Ne pas remplacer ce test par un test sur la base commune.

Les trois démonstrations doivent être exécutées sur la version livrée. Aucun bonus Kafka/RabbitMQ, tracing, Kubernetes ou CI revendiqué. Le barème plafonne l'ensemble des bonus à +2 points et la note totale à 20.
