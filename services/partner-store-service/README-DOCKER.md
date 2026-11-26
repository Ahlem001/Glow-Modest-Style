# Partner Store - lancement Docker

Le dossier `contracts/` à la racine contient le XSD officiel. Spring-WS génère le WSDL à partir de ce XSD.

## Démarrer depuis la racine du projet
```bash
docker compose up --build -d partner-store-db partner-store-service
docker compose ps
docker compose logs -f partner-store-service
```

WSDL : http://localhost:8086/ws/partnerStore.wsdl
Endpoint SOAP : http://localhost:8086/ws

Dans le réseau Docker, les autres conteneurs utilisent :
`http://partner-store-service:8086/ws`

Pour arrêter : `docker compose down`
Pour supprimer aussi les données DB : `docker compose down -v` (efface le volume).
