<<<<<<< HEAD
# Glow & Modest Style

Plateforme de conseil beauté et mode modeste organisée en microservices.

## Services inclus dans ce dépôt

| Microservice | Responsable | Port | Technologie |
|---|---|---:|---|
| API Gateway | Équipe | 8087 | Spring Cloud Gateway / WebFlux |
| Catalog Service | Mariem Kallel | 8082 | Spring Boot REST, JPA, H2 |
| Favorites & Feedback Service | Hadil Abdelkafi | 8083 | Spring Boot REST, JPA, H2 |

Les autres routes déjà prévues dans l'API Gateway (Profile, Planner, Recommendation et Partner Store) sont conservées. Leurs services ne sont pas ajoutés par cette intégration.

## Structure

```text
Glow-Modest-Style-main/
├── api-gateway/
├── services/
│   ├── catalog-service/
│   └── favorites-feedback-service/
├── tests/
│   └── gateway-mock/
└── docker-compose.yml
```

## Lancement recommandé avec Docker Compose

À la racine du projet :

```bash
docker compose up --build
```

Pour arrêter les conteneurs :
=======
# Glow-Modest-Style

Application de gestion et de recommandations de tenues modestes, organisée en microservices.

## Lancer les services avec Docker Compose

Exécutez les commandes depuis la racine du projet, dans le dossier qui contient `docker-compose.yml`.

### Démarrage

Vérifier la configuration Docker Compose :

```bash
docker compose config --quiet
```

Construire les images et démarrer tous les services en arrière-plan :

```bash
docker compose up --build -d
```

Vérifier l'état des conteneurs :

```bash
docker compose ps
```

### Services et adresses locales

| Service | Type | Port local |
|---|---|---:|
| API Gateway | REST / proxy | `8087` |
| Profile Service | REST | `8081` |
| Catalog Service | REST | `8082` |
| Planner Service | REST | `8083` |
| Favorites Service | REST | `8085` |
| Partner Store | SOAP | `8086` |
| Recommendation Service | gRPC | `9090` |

Pour les appels depuis l'ordinateur hôte, utilisez `http://localhost:<port>`. Entre conteneurs, Docker Compose utilise les noms des services, par exemple `http://catalog-service:8082`; n'utilisez pas `localhost` pour joindre un autre conteneur.

L'interface REST publique passe par le Gateway : `http://localhost:8087`.

### Vérifier le routage

Ces commandes vérifient que le Gateway répond et transmet les requêtes :

```bash
curl -i http://localhost:8087/api/profiles
curl -i http://localhost:8087/api/catalog/products
curl -i http://localhost:8087/api/v1/plans/999
```

Les deux premières requêtes devraient répondre `200 OK` (les listes peuvent être vides). La dernière devrait répondre `404 Not Found` avec `PLAN_NOT_FOUND` si le plan `999` n'existe pas; cela confirme que la route Planner est atteinte.

Le WSDL du Partner Store est disponible directement à `http://localhost:8086/ws/partnerStore.wsdl`.

### Générer et relire un plan

Créez d'abord un profil et un produit à l'aide des exemples ci-dessous. Remplacez l'adresse e-mail par une valeur unique si vous rejouez la commande, puis notez les identifiants `id` retournés.

```bash
curl -i -X POST http://localhost:8087/api/profiles \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Demo User","email":"demo-user@example.com","stylePreference":"elegant","favoriteColors":"beige","budget":150}'
```

```bash
curl -i -X POST http://localhost:8087/api/catalog/products \
  -H 'Content-Type: application/json' \
  -d '{"name":"Demo Hijab","description":"Produit de test","category":"HIJAB","brand":"Glow Demo","price":35,"currency":"TND","imageUrl":"https://example.com/hijab.jpg"}'
```

Générez un plan en remplaçant `PROFILE_ID` par l'identifiant du profil retourné :

```bash
curl -i -X POST http://localhost:8087/api/v1/plans/generate \
  -H 'Content-Type: application/json' \
  -d '{"profileId":PROFILE_ID,"occasion":"WEDDING","budget":150,"includeRoutine":true,"routineTypes":["MAKEUP","SKINCARE"]}'
```

Notez l'identifiant `id` du plan dans la réponse, puis relisez-le :

```bash
curl -i http://localhost:8087/api/v1/plans/PLAN_ID
```

Remplacez `PLAN_ID` par l'identifiant retourné. Une réponse `200 OK` confirme que le plan a été sauvegardé et peut être relu.

Le stock de démonstration de l'ID produit `1` est une donnée de test, pas un inventaire réel. Les autres produits peuvent retourner une disponibilité `UNKNOWN` tant qu'ils ne sont pas enregistrés dans le Partner Store.

### Logs et redémarrage

Afficher les logs d'un service :

```bash
docker compose logs -f planner-service
```

Remplacez `planner-service` par le nom du service à diagnostiquer. Pour reconstruire et redémarrer un service après une modification de code :

```bash
docker compose up -d --build recommendation-service
```

Remplacez `recommendation-service` par le service concerné.

### Arrêt

Arrêter et supprimer les conteneurs sans supprimer les données persistées dans les volumes :
>>>>>>> be64b1236b4ba526435975e8865b98af280a64a8

```bash
docker compose down
```

<<<<<<< HEAD
Pour arrêter et supprimer également les volumes H2 (donc les données persistées) :
=======
Supprimer également les volumes de bases de données (cela efface les données locales) :
>>>>>>> be64b1236b4ba526435975e8865b98af280a64a8

```bash
docker compose down -v
```
<<<<<<< HEAD

## Lancement séparé avec Maven

Démarrer chaque composant dans un terminal séparé :

```bash
cd services/catalog-service
mvn spring-boot:run
```

```bash
cd services/favorites-feedback-service
mvn spring-boot:run
```

```bash
cd api-gateway
./mvnw spring-boot:run
```

Sous Windows, utiliser `mvnw.cmd spring-boot:run` dans le dossier `api-gateway`.

## Documentation Swagger

- Catalog Service : http://localhost:8082/swagger-ui.html
- Favorites & Feedback : http://localhost:8083/swagger-ui.html

## Tester directement les services

### Catalog – Mariem

- `GET http://localhost:8082/api/v1/products`
- `GET http://localhost:8082/api/v1/products/1`
- `GET http://localhost:8082/api/v1/products/search?category=Hijab&minPrice=10&maxPrice=50`
- `POST http://localhost:8082/api/v1/products`
- `PUT http://localhost:8082/api/v1/products/1`
- `DELETE http://localhost:8082/api/v1/products/1`

### Favorites & Feedback – Hadil

- `GET http://localhost:8083/api/v1/favorites/users/10`
- `POST http://localhost:8083/api/v1/favorites`
- `DELETE http://localhost:8083/api/v1/favorites/users/10/products/25`
- `GET http://localhost:8083/api/v1/favorites/products/25/feedback`
- `GET http://localhost:8083/api/v1/favorites/users/10/feedback`
- `POST http://localhost:8083/api/v1/favorites/feedback`
- `PUT http://localhost:8083/api/v1/favorites/feedback/1`
- `DELETE http://localhost:8083/api/v1/favorites/feedback/1`

## Passer par l'API Gateway

Les routes publiques existantes sont conservées ; la Gateway réécrit les préfixes vers les chemins REST versionnés des deux vrais services :

- Catalog : `http://localhost:8087/api/catalog` → `/api/v1/products`
- Favorites & Feedback : `http://localhost:8087/api/favorites/...` → `/api/v1/favorites/...`

Les URLs des services derrière la Gateway sont configurables par variables d'environnement. Docker Compose utilise les noms DNS des conteneurs (`catalog-service` et `favorites-feedback-service`).

## Données et tests

Chaque service possède sa propre base H2. En lancement Docker, les bases sont persistées dans les volumes `catalog_data` et `favorites_data`. Les tests automatisés se lancent dans chaque dossier de service avec `mvn test`.

Les scripts `tests/gateway-mock/` restent présents pour tester la Gateway avec des mocks. Ne lance pas les mocks Catalog/Favorites en même temps que les vrais services : ils utilisent les mêmes ports 8082 et 8083.

## Versions

Les deux services métier sont alignés sur Spring Boot 3.3.5 et Java 17, conformément aux exigences techniques du sujet. L'API Gateway conserve les versions Maven déjà présentes dans le projet initial.
=======
>>>>>>> be64b1236b4ba526435975e8865b98af280a64a8
