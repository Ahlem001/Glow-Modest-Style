# Glow & Modest Style

**Plateforme web de mode modeste et de beauté — Architecture SOA et microservices**

Mini-projet SOA · Institut International de Technologie (IIT), Sfax  
Année universitaire 2026–2027 · Encadrante : Dr. Ing. Ghada Feki

## 1. Présentation

Glow & Modest Style est une application web qui réunit des boutiques partenaires, leurs catalogues et leurs stocks au sein d'une même plateforme. Elle permet aux clientes de découvrir des produits, de composer des tenues et des routines personnalisées, de recevoir des conseils et de participer à des défis récompensés par des coupons de réduction. Les partenaires disposent d'un espace de gestion de leurs produits, stocks et commandes ; l'administrateur supervise la plateforme.

Le projet applique les principes d'une architecture orientée services (SOA) en combinant neuf microservices métier, une API Gateway, trois styles de communication (REST, gRPC et SOAP) et un déploiement conteneurisé avec Docker Compose. Le périmètre de livraison est exclusivement web.

## 2. Fonctionnalités

| Espace | Fonctionnalités principales |
|---|---|
| Visiteur | Consultation du catalogue, des looks et des contenus d'inspiration publics. |
| Cliente | Authentification, profil et préférences, favoris et avis, génération de looks et de routines, assistant IA, analyse de produits beauté, défis avec preuves photo, coupons et commandes. |
| Partenaire | Gestion de ses produits, de ses médias, de son stock et suivi des commandes de sa boutique. |
| Administrateur | Gestion des comptes professionnels, partenaires, catalogue, médias, stocks, commandes et suivi des participations aux défis. |

Le paiement est simulé : aucune transaction bancaire réelle n'est effectuée. Les analyses de produits beauté constituent une aide informative, et non un diagnostic médical.

## 3. Architecture générale

```text
               +------------------------------------------------------------+
               | Visiteur / Cliente / Partenaire / Administrateur           |
               +------------------------------------------------------------+
                                              |
                                         HTTP :3000
                                              v
               +------------------------------------------------------------+
               | Frontend React / TypeScript / Nginx                        |
               | Port hote 3000 -> port conteneur 80                        |
               +------------------------------------------------------------+
                                              |
                           HTTP / JSON / multipart ; reponses SSE
                                              v
               +------------------------------------------------------------+
               | API Gateway :8087                                          |
               | Spring Cloud Gateway / WebFlux / JWT HS256                 |
               | Routage REST / relais SOAP / adaptateurs gRPC              |
               +------------------------------------------------------------+
                                              |
              +-------------------------------+-------------------------------+
             |                               |                               |
            REST                        REST / SOAP                     gRPC / REST
             v                               v                               v
+--------------------------+    +--------------------------+    +--------------------------+
| Profile :8081            |    | Partner Store :8086      |    | Assistant                |
| Comptes / profils        |    | Stock / commandes        |    | gRPC 9091 / HTTP 8091    |
| DB : profile-db          |    | DB : partner-store-db    |    | Gemini / sans BD dediee  |
+--------------------------+    +--------------------------+    +--------------------------+
+--------------------------+                                    +--------------------------+
| Catalog :8082            |                                    | Beauty Scanner           |
| Produits / medias        |                                    | gRPC 9093 / HTTP 8093    |
| DB : catalog-db          |                                    | Open Beauty Facts        |
+--------------------------+                                    | Sans BD dediee           |
+--------------------------+                                    +--------------------------+
| Favorites :8085          |                                    +--------------------------+
| Favoris / avis           |                                    | Glow Challenges          |
| DB : favorites-db        |                                    | gRPC 9094 / HTTP 8094    |
+--------------------------+                                    | Defis / photos / coupons |
+--------------------------+                                    | DB : challenges-db       |
| Planner :8083            |                                    +--------------------------+
| Plans / orchestration    |
| DB : planner-db          |
+--------------------------+
              | gRPC RankProducts (unary)
              v
+--------------------------+
| Recommendation           |
| gRPC 9090 / HTTP 8080    |
| OpenAI / scoring Java    |
| Sans BD dediee           |
+--------------------------+

Appels directs entre services (en plus du routage Gateway)
---------------------------------------------------------
Planner         -- REST --> Profile, Catalog
Planner         -- SOAP --> Partner Store
Recommendation  -- REST --> Catalog
Catalog         -- REST --> Profile
Assistant       -- REST --> Catalog
Partner Store   -- REST --> Catalog, Glow Challenges
Glow Challenges -- REST --> Catalog, Profile

Services externes : requetes HTTP(S)
------------------------------------
Assistant       --> Gemini API
Glow Challenges --> Gemini API
Recommendation  --> OpenAI API
Beauty Scanner  --> Open Beauty Facts

Infrastructure : Docker Compose / glow-network (bridge)
17 conteneurs | 6 bases PostgreSQL 16 | 7 volumes nommes
```

Les blocs empilés dans une même colonne sont des destinations indépendantes de Gateway, et non des appels en chaîne. Recommendation est appelé directement par Planner ; il n'est pas une route métier de Gateway. Les six bases sont accessibles par leur service propriétaire ; les références entre domaines sont échangées par API.

L'API Gateway centralise les accès HTTP du frontend, le routage et les contrôles JWT. Elle adapte les appels HTTP vers gRPC pour l'assistant, le scanner et les défis. Les flux de réponse destinés au navigateur peuvent être transmis sous forme de Server-Sent Events (SSE).

Les services communiquent également directement entre eux. Le Planner orchestre notamment Profile, Catalog, Recommendation et Partner Store pour élaborer un plan personnalisé. Les domaines persistants appliquent le principe *Database per Service* : six bases PostgreSQL distinctes. Recommendation, Assistant et Beauty Scanner effectuent des calculs à la demande sans base de données métier dédiée.

### 3.1. Microservices et composants

| Composant | Responsabilité | API métier | HTTP interne | gRPC interne | Port(s) publié(s) sur l’hôte | Stockage |
|---|---|---|---:|---:|---|---|
| Profile | Comptes, authentification, profils et partenaires | REST | 8081 | — | 8081 | `profile-db` |
| Catalog | Produits, looks, routines et médias | REST | 8082 | — | 8082 | `catalog-db` |
| Favorites & Feedback | Favoris et avis | REST | 8085 | — | 8085 | `favorites-db` |
| Planner | Composition de looks et routines, orchestration métier | REST | 8083 | — | 8083 | `planner-db` |
| Partner Store | Stock, disponibilité, commandes, coupons et paiement simulé | SOAP / REST | 8086 | — | 8086 | `partner-store-db` |
| Recommendation | Scoring et classement des produits | gRPC | 8080 | 9090 | 9090 | Sans BD dédiée |
| Assistant | Conseils conversationnels, contexte du catalogue | gRPC | 8091 | 9091 | 8091, 9091 | Sans BD dédiée |
| Beauty Scanner | Analyse des ingrédients et recherche par code-barres | gRPC | 8093 | 9093 | 8093, 9093 | Sans BD dédiée |
| Glow Challenges | Défis, preuves photo, progression, points et coupons | gRPC / REST | 8094 | 9094 | 8094, 9094 | `challenges-db` |
| API Gateway | Routage, sécurité et adaptation de protocoles | HTTP | 8087 | — | 8087 | Sans BD dédiée |
| Frontend | Interface web cliente et back-office | HTTP | 80 | — | 3000 | Fichiers statiques |

Les services gRPC disposent aussi d'un serveur HTTP Spring Boot, notamment pour le contrôle de santé `/actuator/health`. Pour Glow Challenges, ce serveur expose en outre les API REST d'avantages (`/internal/benefits/{userId}`) et de suivi administratif (`/api/admin/challenges/participations`). Le port HTTP 8080 de Recommendation reste interne au réseau Docker ; il n'est pas publié sur l'hôte. Les ports techniques publiés des services et de Gateway sont liés à `127.0.0.1` dans le Compose principal. Les bases PostgreSQL écoutent sur 5432 dans leurs conteneurs, sans publication de port dans ce fichier.

Le frontend est différent : la déclaration `3000:80` est un *port mapping* Docker. Nginx écoute sur 80 dans son conteneur, tandis que le navigateur accède à `http://localhost:3000`. Nginx relaie les appels API vers `api-gateway:8087`. Il ne s'agit pas de deux serveurs du frontend.

### 3.2. Communications et contrats

| Style | Format / contrat | Utilisation |
|---|---|---|
| REST | HTTP, JSON, OpenAPI 3 | Ressources web et échanges interservices, notamment les données de profil et de catalogue. |
| gRPC | HTTP/2, Protocol Buffers | Classement de produits, assistant, analyse beauté et défis. |
| SOAP | XML, XSD et WSDL | Consultation du stock et contrôle de disponibilité auprès de Partner Store. |
| SSE | HTTP, `text/event-stream` | Transmission progressive de résultats vers le navigateur par la Gateway. |

Les contrats gRPC versionnés sont conservés dans `contracts/grpc/`. Les fichiers OpenAPI JSON sont conservés dans `contracts/openapi/generated/`. Le contrat SOAP est défini dans `contracts/soap/partner-store.xsd` et décrit par `partner-store.wsdl` ; il expose deux opérations, `CheckAvailability` et `GetProductStock`, ainsi que des SOAP Faults typés.

| Service gRPC | Unary | Server streaming | Client streaming |
|---|---|---|---|
| Recommendation | `RankProducts` | `StreamRecommendations` | — |
| Assistant | `Chat` | `StreamChat` | — |
| Beauty Scanner | `AnalyzeProduct` | `StreamIngredientAnalysis` | — |
| Glow Challenges | `SubmitProgress`, `JoinChallenge`, etc. | `StreamLeaderboard` | `SubmitPhotos` |

Le RPC `SubmitPhotos` permet à Gateway d'envoyer plusieurs messages de preuve photo et de recevoir une seule réponse globale. Les anciens RPC restent disponibles. Aucun streaming bidirectionnel n'est revendiqué.

### 3.3. Parcours de génération d'un plan

1. Le frontend transmet la demande de plan au Planner via Gateway.
2. Planner récupère les préférences du profil et les données du catalogue par REST.
3. Planner appelle `RankProducts` via un stub gRPC bloquant ; Recommendation retourne des produits classés en fonction des critères.
4. Planner compose les articles selon les catégories, les contraintes et le budget, puis vérifie la disponibilité via SOAP.
5. Le plan est enregistré dans `planner-db` et retourné au frontend. Un classement de secours permet un résultat partiel en cas d'échec de Recommendation.

## 4. Technologies

| Domaine | Technologies et outils |
|---|---|
| Backend | Java 17 ; Java 21 pour Catalog ; Spring Boot 3.3.x, 3.4.x et 4.1.x selon les modules ; Maven |
| Services web | Spring Web, Spring Cloud Gateway / WebFlux, Springdoc OpenAPI, Swagger UI, gRPC Java, Protocol Buffers, Spring Web Services |
| Données | PostgreSQL 16, Spring Data JPA / Hibernate selon les services, Spring JDBC pour Challenges, Flyway pour Catalog |
| Sécurité et résilience | Spring Security, JWT HS256, Resilience4j, Spring Boot Actuator |
| Frontend | React 19, TypeScript, Vite, ZXing, Nginx |
| Services externes | Gemini API (Assistant et validation des preuves photo), OpenAI API (Recommendation), Open Beauty Facts (Beauty Scanner) |
| Déploiement | Docker, Docker Compose, images multi-stage, réseau bridge et volumes nommés |
| Qualité et collaboration | JUnit, Mockito, Testcontainers, Pact, Postman, curl, grpcurl, Git et GitHub |

## 5. Structure du dépôt

```text
.
├── api-gateway/                 # Routage, JWT, adaptateurs gRPC
├── frontend/                    # Application web React / TypeScript
├── services/
│   ├── profile-service/
│   ├── catalog-service/
│   ├── favorites-feedback-service/
│   ├── planner-service/
│   ├── partner-store-service/
│   ├── recommendation-service/
│   ├── assistant-service/
│   ├── beauty-scanner-service/
│   └── glow-challenges-service/
├── contracts/                   # OpenAPI, Protocol Buffers, XSD et WSDL
├── tests/                       # Postman, Pact et scénarios manuels
├── scripts/                     # Initialisation, export et vérifications
├── docs/                        # Documentation technique
├── docker-compose.yml
├── .env.example
└── README.md
```

## 6. Installation et exécution

### Prérequis

- Git, Docker Engine ou Docker Desktop, Docker Compose v2.
- Bash et Python 3 pour les scripts d'initialisation et de vérification (WSL ou environnement Bash sous Windows).
- JDK 21 et Maven pour exécuter les tests Java hors Docker ; Node.js 22 et npm pour les tests du frontend.
- Accès Internet pour la construction initiale des images et les services externes. Les fonctionnalités IA nécessitent des clés et des modèles autorisés.

### Démarrage d'une installation neuve

```bash
git clone https://github.com/Ahlem001/Glow-Modest-Style.git
cd Glow-Modest-Style
bash scripts/init-env.sh
```

Le script génère un fichier `.env` local et conserve un fichier existant. Renseigner les paramètres des fournisseurs IA dans ce fichier, sans les publier. Pour initialiser les comptes de démonstration sur une installation de test neuve, exécuter facultativement `bash scripts/prepare-demo-accounts.sh` ; le script affiche les identifiants à conserver de manière privée.

```bash
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
```

Docker Compose définit 17 conteneurs (neuf services métier, Gateway, frontend et six bases), le réseau `glow-network` et sept volumes nommés. Les Dockerfiles multi-stage séparent compilation et exécution. Les contrôles de santé (Actuator, `pg_isready`) et `depends_on` organisent le démarrage. Les ports de test des services sont publiés sur l'interface locale ; le frontend est publié sur le port 3000.

Sur une installation existante, conserver le fichier `.env`, le nom du projet Compose et les volumes. Sauvegarder les données avant toute migration. Ne pas utiliser `docker compose down -v` si les données doivent être conservées.

### Configuration externe

| Variables | Utilisation |
|---|---|
| `GLOW_JWT_SECRET`, `ADMIN_*`, `GLOW_SEED_*`, `*_DB_PASSWORD` | Authentification, comptes et accès aux bases |
| `GEMINI_API_KEY`, `GEMINI_MODEL`, `GEMINI_CHALLENGES_MODEL` | Assistant et validation des preuves photo |
| `OPENAI_API_KEY`, `OPENAI_MODEL`, `OPENAI_BASE_URL`, `OPENAI_FASHION_ENABLED` | Classement assisté par OpenAI |
| `OPENBEAUTYFACTS_BASE_URL`, `OPENBEAUTYFACTS_TIMEOUT_MS` | Recherche de données cosmétiques |

La disponibilité des réponses IA dépend des clés, modèles, quotas et de la connectivité. Les mécanismes de repli ne prouvent pas que l'appel au fournisseur a réussi. Le fichier `.env` réel n'est pas destiné au dépôt Git.

### Points d'accès locaux

| Ressource | URL |
|---|---|
| Application web | <http://localhost:3000> |
| Swagger UI central (Gateway) | <http://localhost:8087/swagger-ui.html> |
| OpenAPI dynamique Gateway | <http://localhost:8087/v3/api-docs> |
| WSDL Partner Store | <http://localhost:8086/ws/partnerStore.wsdl> |

Pour Swagger, sélectionner le service dans le menu, utiliser l'API de connexion Profile (`/api/v1/auth/login` via Gateway), puis renseigner le JWT dans **Authorize** pour les opérations protégées. Les services REST disposent également de leurs propres documentations interactives.

## 7. Sécurité et résilience

Profile émet les JWT signés. Gateway contrôle la signature, l'expiration, l'émetteur et les rôles `CLIENT`, `PARTNER` et `ADMIN`. Les services appliquent les contrôles métier et d'appartenance nécessaires. Les mots de passe et secrets sont externalisés ; aucun identifiant réel n'est requis dans le dépôt. Les communications internes utilisent le réseau Docker de confiance ; TLS de production et gestion centralisée des secrets restent des mesures de déploiement à prévoir.

Planner fixe une deadline à ses appels gRPC. Pour `UNAVAILABLE` et `DEADLINE_EXCEEDED`, Resilience4j effectue au maximum trois tentatives, avec backoff exponentiel (300 ms puis 600 ms). Si Recommendation reste indisponible, le Planner utilise l'ordre du catalogue et peut produire un plan `PARTIAL`. Les appels REST/SOAP utilisent des timeouts configurables. Ces mécanismes sont distincts des healthchecks Docker.

## 8. Tests et documentation des API

Les suites de tests incluent des tests unitaires Java, des tests de contrat, des tests d'intégration et des scénarios de recette. Les commandes suivantes permettent de les exécuter sur la version livrée ; la présence d'un test dans le dépôt ne constitue pas une preuve de réussite.

```bash
bash scripts/run-tests.sh
python3 scripts/verify-soap-contract.py
python3 scripts/verify-soap-contract.py --live
```

Docker doit être actif pour les tests Testcontainers ; la vérification SOAP `--live` nécessite le service Partner Store démarré. Les essais modifiant des données doivent être réalisés dans un environnement de test isolé.

| Ressource | Description |
|---|---|
| [Recette Postman](tests/postman/README.md) | Collection HTTP/SOAP, environnement de test et scénarios de recette |
| [Tests gRPC](tests/postman/GRPC.md) | Recette gRPC native, exemples grpcurl et Client streaming SubmitPhotos |
| [Contrats OpenAPI](contracts/openapi/README.md) | Instantanés OpenAPI JSON, procédure d’export et Swagger UI |
| [Contrat SOAP](contracts/soap/README-partner-store.md) | XSD, WSDL, opérations et Faults |
| [JWT, Pact et Testcontainers](docs/BONUS.md) | Tests et démonstrations complémentaires |
| [Routes de l'API](docs/architecture/API.md) | Points d'accès et échanges |
| [État de validation](docs/ETAT_VALIDATION.md) | Plan de validation et preuves à recueillir (périmètre web) |

Les instantanés OpenAPI doivent être réexportés après validation du backend avec `bash scripts/export-contracts.sh`, puis Gateway reconstruite si ses documents embarqués ont été actualisés.

## 9. Exploitation

```bash
docker compose ps -a
docker compose logs --tail=100 planner-service
docker compose logs --tail=100 api-gateway
docker stats --no-stream
```

Pour une démonstration de résilience, suivre le scénario de panne simulée dans le guide Postman : arrêter uniquement Recommendation, générer un plan, observer le statut `PARTIAL` et les logs de retry, puis redémarrer Recommendation et vérifier le retour à `COMPLETE`. Ce scénario nécessite les autres dépendances saines et une base de test.

## 10. Équipe et contributions

| Membre | Responsabilité |
|---|---|
| Amina | Profile Service |
| Mariem | Catalog Service et Assistant Service |
| Tasnime | API Gateway, contrats et intégration |
| Amal | Frontend web, Planner Service et Glow Challenges Service |
| Hadil | Favorites & Feedback Service et Beauty Scanner Service |
| Molka | Recommendation Service |
| Ahlem | Partner Store Service, SOAP et Pact |

