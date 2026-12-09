# Partner Store Service

## Responsabilité
Stocks par boutique, coupons, commandes et paiement simulé.

| Élément | Valeur |
|---|---|
| Protocole et port | SOAP/REST 8086 |
| Stockage | partner_store_db |
| Nom Compose | `partner-store-service` |

## Contrat et opérations
`/ws/partnerStore.wsdl`, `/ws` (CheckAvailability, GetProductStock), `/api/v1/stock`, `/api/v1/partner-store/payments/**`.

## Dépendances et configuration
PostgreSQL, Catalog REST et Challenges REST ; rôle ADMIN/PARTNER pour stocks.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build partner-store-service
docker compose logs --tail=80 partner-store-service
mvn -f services/partner-store-service/pom.xml verify
```
Tests SOAP, Fault, paiement et stock ; scénario de consommation d’une unité. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.

## SOAP Fault contractuel
Les deux opérations déclarent un Fault dans le WSDL généré à partir du XSD. Tester `PartnerWsdlContractTest` et `PartnerSoapIntegrationTest`, puis vérifier le WSDL live et le détail XML du Fault avec Postman. Voir [contrat SOAP](../../contracts/soap/README-partner-store.md).
