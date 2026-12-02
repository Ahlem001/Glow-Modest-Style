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

```bash
docker compose down
```

Supprimer également les volumes de bases de données (cela efface les données locales) :

```bash
docker compose down -v
```
