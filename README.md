# Glow & Modest Style — Mini-projet SOA

Application de mode modeste et beauté : catalogue partagé, partenaires, stocks, comptes clients, favoris et avis, recommandations et planification de looks, assistant, scanner beauté, défis à preuves photo et coupons, commandes et paiement simulé. React/Vite + Spring Boot, PostgreSQL, REST, SOAP et gRPC. 

## Architecture

```mermaid
flowchart LR
  F[React / Nginx 3000] -->|HTTP| G[API Gateway 8087]
  G -->|REST| P[Profile 8081]
  G -->|REST| C[Catalog 8082]
  G -->|REST| V[Favorites 8085]
  G -->|REST| L[Planner 8083]
  G -->|REST / SOAP| S[Partner Store 8086]
  G -->|gRPC| A[Assistant 9091]
  G -->|gRPC| B[Beauty Scanner 9093]
  G -->|gRPC / REST| H[Glow Challenges 9094 / 8094]
  L -->|REST| P
  L -->|REST| C
  L -->|gRPC| R[Recommendation 9090]
  L -->|SOAP| S
  L -->|REST| H
  R -->|REST| C
  R -->|HTTPS| O[OpenAI]
  B -->|HTTPS| E[Open Beauty Facts]
  Mobile[Expo mobile] -->|HTTP via Nginx| F
  A -->|REST| C
  S -->|REST| C
  S -->|REST| H
  H -->|REST| C
  H -->|REST| P
  H -->|HTTPS| M[Gemini]
  A -->|HTTPS| M
  P --> PD[(profile-db)]
  C --> CD[(catalog-db)]
  V --> VD[(favorites-db)]
  L --> LD[(planner-db)]
  S --> SD[(partner-store-db)]
  H --> HD[(challenges-db)]
```

| Service | Choix du protocole et responsabilité | Stockage | Ports locaux |
|---|---|---|---|
| Profile | REST : comptes/profils/partenaires, CRUD web | PostgreSQL dédié | 8081 |
| Catalog | REST : recherche paginée, produits/looks/routines/médias | PostgreSQL dédié | 8082 |
| Favorites & Feedback | REST : favoris et avis | PostgreSQL dédié | 8085 |
| Planner | REST : composition de plans; clients REST, SOAP et gRPC | PostgreSQL dédié | 8083 |
| Partner Store | SOAP contract-first : interopérabilité des stocks; REST : commandes, coupons et paiement | PostgreSQL dédié | 8086 |
| Recommendation | gRPC : classement unaire et streaming de résultats | Calcul sans état, source Catalog | 9090 (HTTP santé interne 8080) |
| Assistant | gRPC : réponses unaires et streaming de texte | Calcul sans état; historique transmis par client | 9091 / 8091 |
| Beauty Scanner | gRPC : analyse et streaming d'ingrédients, recherche Open Beauty Facts | Calcul sans état | 9093 / 8093 |
| Glow Challenges | gRPC : progression, récompenses et leaderboard streaming; REST administratif | PostgreSQL dédié | 9094 / 8094 |
| API Gateway | Entrée HTTP et adaptateurs gRPC/SOAP, routage | Sans état | 8087 |
| Frontend | React servi par Nginx, même origine pour les API | Fichiers statiques | 3000 |

REST est choisi pour les ressources web, SOAP pour un contrat partenaire explicite et gRPC pour les appels internes typés et les flux. Les trois services de calcul n'enregistrent pas de données métier durables: la source de vérité reste le catalogue/profil selon le cas. Six bases isolées; réseau Docker `glow-network`, découverte via DNS Compose. Les contrats `.proto` sont versionnés v1; les anciens numéros de champs restent stables.

## Installation et lancement

Prérequis : Docker Engine et Docker Compose v2, Bash, Python 3, accès Internet pour construire les images. Sur un PC 8 Gio, fermer les applications lourdes et prévoir du swap ; ne pas arrêter les projets d'autres équipes. Maven/JDK compatible avec les POM et Node.js sont nécessaires pour les tests hors Docker ; Postman Desktop et grpcurl pour la recette.

```bash
bash scripts/init-env.sh
# Facultatif : créer les comptes de démonstration sur une installation neuve
bash scripts/prepare-demo-accounts.sh
docker compose up -d --build --wait
docker compose ps
```

`init-env.sh` génère des secrets locaux et ne remplace pas un `.env` existant. La commande Compose lance les 17 conteneurs après configuration initiale. Ne pas commiter `.env`. Renseigner seulement les clés autorisées dans `.env` :

| Variable | Usage |
|---|---|
| `GEMINI_API_KEY`, `GEMINI_MODEL`, `GEMINI_CHALLENGES_MODEL` | Assistant et preuve photo de défis ; [Google AI Studio](https://aistudio.google.com/apikey) |
| `OPENAI_API_KEY`, `OPENAI_MODEL`, `OPENAI_BASE_URL`, `OPENAI_TIMEOUT_SECONDS`, `OPENAI_FASHION_ENABLED` | Recommendation ; [OpenAI API keys](https://platform.openai.com/api-keys). Modèle conservé du projet, vérifier l'accès avec votre clé. Scoring Java en repli. |
| `OPENBEAUTYFACTS_BASE_URL`, `OPENBEAUTYFACTS_TIMEOUT_MS` | Recherche publique de produits cosmétiques, sans clé |
| `GLOW_JWT_SECRET`, `ADMIN_*`, `GLOW_SEED_*`, `*_DB_PASSWORD` | Authentification et PostgreSQL ; valeurs locales privées |
| `GLOW_JAVA_TOOL_OPTIONS` | Limites JVM selon la machine |

Sans clés IA, le site et les scénarios déterministes restent utilisables ; assistant et recommandation ont un repli, les preuves de défi nécessitant Gemini peuvent être refusées. Aucun paiement réel dans le scénario de paiement virtuel. Les données métier initiales sont créées par les migrations/initialiseurs ; les données personnelles, commandes historiques et sauvegardes ne font pas partie du dépôt. Le catalogue initial comprend 178 produits et 136 références médias, sous réserve d'une installation initiale réussie.

Sur installation existante, conserver le `.env`, le nom de projet Compose et les volumes. Sauvegarder avant migration. Ne jamais exécuter `docker compose down -v` sur une base à conserver. `scripts/adopt-existing-env.sh` aide à reprendre les paramètres des conteneurs existants ; lire son contenu avant exécution. Le bootstrap peut réinitialiser le compte ADMIN selon `.env` ; réserver l'environnement à un seul déploiement applicatif et protéger les identifiants. Les bases locales ne sont pas automatiquement partagées entre ordinateurs.

## Accès et documentation interactive

- Site : http://localhost:3000 (client, admin, partenaire via `/connexion`).
- **Swagger UI central : http://localhost:8087/swagger-ui.html**. Sélecteur : Gateway IA/challenges (OpenAPI live), Profile, Catalog, Planner, Favorites, Partner Store, Challenges (instantanés adaptés aux routes Gateway). Se connecter via Profile → `/api/v1/auth/login`, copier le JWT, puis Authorize et coller le token seul dans le schéma bearerAuth. Changer de token selon rôle. Les routes REST directes disposent également de leur Swagger UI et `/v3/api-docs`.
- Contrats : [OpenAPI](contracts/openapi/README.md), [SOAP](contracts/soap/README-partner-store.md), `contracts/grpc/` (quatre `.proto` v1).
- SOAP : http://localhost:8086/ws/partnerStore.wsdl ; deux opérations et Fault. Les ports directs sont uniquement pour les tests locaux.

| REST | Swagger UI |
|---|---|
| Gateway | http://localhost:8087/swagger-ui.html |
| Profile | http://localhost:8081/swagger-ui.html |
| Catalog | http://localhost:8082/swagger-ui.html |
| Planner | http://localhost:8083/swagger-ui.html |
| Favorites | http://localhost:8085/swagger-ui.html |
| Partner Store | http://localhost:8086/swagger-ui.html |
| Challenges administratif | http://localhost:8094/swagger-ui.html |

Exemples :

```bash
curl -fsS 'http://localhost:3000/api/v1/catalog/products?size=10'
curl -fsS http://localhost:8087/v3/api-docs
curl -fsS http://localhost:8086/ws/partnerStore.wsdl
grpcurl -plaintext -max-time 30 -import-path contracts/grpc/recommendation/v1 -proto recommendation.proto -d '{"criteria":{"style":"casual","max_budget":200},"limit":3}' localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts
```

## Tests et résilience

- [Postman — collection REST/SOAP et environnement](tests/postman/README.md), [gRPC natif](tests/postman/GRPC.md). Importer les deux JSON, renseigner des comptes de test et exécuter les dossiers selon le guide. Les écritures requièrent un opt-in. Le test de panne simulée arrête uniquement Recommendation et démontre Planner `PARTIAL`, puis `COMPLETE` après reprise.
- `bash scripts/run-tests.sh` : suites Maven, tests de navigation et build du frontend. Docker requis pour Testcontainers. `cd frontend && npm ci && npm run test:navigation` pour les tests de logique seuls.
- `bash scripts/verify-soa-import.sh` : contrôle des produits, références médias et stocks.
- `bash scripts/export-contracts.sh` : réexporte les sept OpenAPI live et le WSDL, reconstruit les documents du sélecteur Swagger. Après export, reconstruire Gateway pour mettre à jour les instantanés embarqués : `docker compose up -d --build api-gateway` (peut démarrer des dépendances).
- [JWT, Pact, Testcontainers](docs/BONUS.md) ; aucun autre bonus revendiqué.

Actuator, logs stdout/stderr, DNS Docker, délais HTTP et deadlines gRPC, retry/backoff et repli du Planner sont mis en œuvre. Les services de calcul ne possèdent pas de stockage persistant propre ; les six domaines persistants ont une base dédiée. L'API Gateway et le réseau Compose sont les frontières d'accès ; ne pas publier les ports internes en production. HTTPS et gestion de secrets de production à configurer avant livraison réelle.

## Mobile

Le dossier [mobile/](mobile/README.md) contient Expo/React Native. Il utilise le même backend par Nginx/Gateway, sur port 3000, sans clé API côté mobile. Lancer séparément avec Expo Go compatible. Le mobile est complémentaire, pas un conteneur supplémentaire. Les preuves photo de challenges restent dans la version web ; le scanner et la pagination mobile nécessitent une recette sur appareil.

## Dépannage

- `docker compose config --quiet` : vérifier les variables requises sans imprimer les secrets. `docker compose ps -a` et `docker compose logs --tail=100 profile-service` : identifier la dépendance ou le service en erreur.
- Sur un poste peu doté, `COMPOSE_PARALLEL_LIMIT=1 docker compose build`, puis `docker compose up -d --no-build --wait --wait-timeout 300`. Vérifier RAM/swap avec `free -h` et `docker stats --no-stream`.
- Images : vérifier `imageUrl`, HTTP et type MIME réel, même version des ressources statiques pour chaque poste. Les téléversements Catalog et preuves photo sont persistés en base.
- JWT : 401 = token absent/invalide/expiré ; 403 = rôle ou propriétaire interdit. Renouveler la connexion. Les identifiants n'appartiennent pas au dépôt.
- IA : vérifier l'accès au modèle et les quotas, consulter les logs des services sans partager les secrets. Un repli ne prouve pas l'accès au fournisseur.

## Livrables et contributions

`services/`, `api-gateway/`, `frontend/`, `mobile/`, `contracts/`, `tests/`, `scripts/`, `docs/`. Voir [état de validation](docs/ETAT_VALIDATION.md) et [routes](docs/architecture/API.md). Le rapport et la soutenance sont des livrables séparés. Dans le dépôt Git unique, chaque membre conserve ses propres commits et l'enseignante doit avoir accès ; ne pas écraser l'historique par un import unique.

## Contrôle obligatoire du SOAP Fault

`python3 scripts/verify-soap-contract.py` vérifie les deux Faults dans le WSDL livré. Après démarrage, `python3 scripts/verify-soap-contract.py --live` contrôle le WSDL généré et deux réponses SOAP Client Fault HTTP 500 (produit absent et quantité invalide), sans écriture en base. Le script d'export refuse un WSDL qui ne déclare pas ces Faults. Voir `contracts/soap/README-partner-store.md`.
