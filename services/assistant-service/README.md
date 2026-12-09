# Assistant Service

## Responsabilité
Conversation mode/beauté et streaming de texte.

| Élément | Valeur |
|---|---|
| Protocole et port | gRPC 9091, Actuator 8091 |
| Stockage | Sans persistance propre |
| Nom Compose | `assistant-service` |

## Contrat et opérations
`Chat`, `StreamChat` ; Gateway `/api/v1/assistant/chat` et `/chat/stream`.

## Dépendances et configuration
Catalog REST, Gemini via HTTPS ; GEMINI_API_KEY/MODEL ; historique transmis par client.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build assistant-service
docker compose logs --tail=80 assistant-service
mvn -f services/assistant-service/pom.xml verify
```
Test timeout et requêtes Postman/grpcurl. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.
