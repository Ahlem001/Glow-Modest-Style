# Contrats REST et Swagger UI

`generated/*.json` contient sept instantanés issus de la livraison, ajustés statiquement pour les changements identifiés (métadonnées Beauty Scanner et deux opérations DELETE). Ils ne sont pas de nouveaux exports live. Les documents versionnés embarqués dans `api-gateway/src/main/resources/static/openapi/` réécrivent les chemins vers la Gateway et ajoutent `bearerAuth`. La Gateway elle-même expose sa spécification dynamique `/v3/api-docs`. Swagger UI est accessible sur `/swagger-ui.html`.

Après démarrage et validation, exécuter `bash scripts/export-contracts.sh` : export des spécifications Springdoc réelles, WSDL et génération des instantanés Gateway par `scripts/prepare-swagger.py`. Reconstruire Gateway après export. Les contrats manuels YAML redondants ont été remplacés par les documents JSON OpenAPI afin d'éviter deux sources divergentes. Les tests d'exécution sur Swagger restent nécessaires.
