# Recette manuelle — Glow & Modest Style

## Préparation

Démarrer le backend avec Docker Compose. Installer [Postman Desktop](https://www.postman.com/downloads/) et [grpcurl](https://github.com/fullstorydev/grpcurl). Utiliser une instance de test isolée, en particulier pour les dossiers 07–10. Le paiement est virtuel. Les appels IA peuvent consommer des quotas.

Dans Postman, Import → sélectionner `Glow-Modest-Style.postman_collection.json` et `Glow-Local.postman_environment.json`, puis choisir l'environnement **Glow Local — sans secrets**. Ne pas publier les valeurs locales, tokens ni réponses contenant des données personnelles.

Renseigner dans l'environnement, dans cet ordre : `clientEmail`, `clientPassword`, `partnerEmail`, `partnerPassword`, `adminEmail`, `adminPassword` (valeurs de votre installation, ou comptes créés par `scripts/prepare-demo-accounts.sh`). `baseUrl=http://localhost:8087`, `soapUrl=http://localhost:8086`, `productId=1` par défaut ; choisir un produit existant avec stock pour paiement. Les identifiants, JWT et IDs sont récupérés par les requêtes de connexion. Aucun secret livré.

## Ordre des scénarios

| Dossier | Attendu | Mutation |
|---|---|---|
| 00 Swagger/OpenAPI/images | Contrats JSON, UI HTML, MIME image | Non |
| 01 Authentification | 200, JWT et rôle ; erreur 401 | Non |
| 02 Catalogue | Pages, filtres, produit, 404 | Non |
| 03 JWT | 200, 401, 403 et 400 selon cas | Non |
| 04 SOAP | WSDL, deux réponses XML 200, deux Faults 500 | Non |
| 05 IA | Texte assistant, analyse INCI, code-barres, SSE, erreurs | Pas de mutation métier prévue ; quotas externes |
| 06 Challenges/admin | Lectures personnelles et pro | Non |
| 07 CRUD/favoris | 201, 200, 204, 404 ; retrait des objets de test | Oui |
| 08 Planner | 400, 201 COMPLETE/PARTIAL | Plans persistés |
| 09 Paiement | 200 et PAID ; quantité −1 | Commande persistée et stock modifié |
| 10 Challenges | Join, refus sans photo, décision Gemini, photos | Participation persistée |
| 11 Stock | Quantité modifiée puis restaurée | Oui, réversible sans concurrence |
| 12 Inscription | 201 et rôle CLIENT | Compte de test conservé |

Lancer 00–06 dossier par dossier via Runner ou Send. Attendre la réponse et contrôler l'onglet Test Results. Les appels SSE finis peuvent nécessiter un envoi individuel ; une panne externe est un échec à diagnostiquer, pas un test réussi. Configurer le timeout de Postman à 120 000 ms.

Les six drapeaux `allowWrites`, `allowOutage`, `allowPayment`, `allowChallenge`, `allowStock`, `allowRegistration` sont `false` par défaut. Ne les mettre à `true` qu'au moment du scénario correspondant, avec une base isolée. Le Runner n'est pas destiné à exécuter les scénarios 08–10 d'un seul bloc. Remettre les drapeaux à false après chaque test. Si un CRUD échoue au milieu, vérifier l'ID créé puis supprimer uniquement cet objet. Le favori/avis doit être absent avant création ; utiliser un compte jetable.

### Panne simulée — Planner

1. Avec `allowWrites=true`, envoyer « Plan nominal » ; HTTP 201 et `COMPLETE`.
2. Depuis la racine : `docker compose stop recommendation-service`.
3. Mettre `allowOutage=true`, envoyer « Panne simulée Recommendation » ; HTTP 201 et `PARTIAL`. Vérifier `docker compose logs --tail=100 planner-service` (retry et avertissement Recommendation).
4. **Même si le test échoue**, exécuter `docker compose start recommendation-service`, puis `docker compose ps` jusqu'à healthy.
5. Envoyer « Rétablissement » ; HTTP 201 et `COMPLETE`. Remettre les drapeaux à false. Les plans créés restent dans la base de test.

### Paiement

Activer `allowPayment=true`, choisir un produit réellement disponible et un compte CLIENT de test, envoyer les requêtes dans l'ordre. La comparaison de stock suppose l'absence d'achat concurrent ; conserver la commande comme preuve. Aucun débit réel dans ce flux. Ne pas rejouer le paiement pour corriger un échec sans contrôler l'état de la commande.

### Challenges

Choisir `challengeId` retourné par « Défis actifs ». Activer `allowChallenge=true`. Envoyer Join, puis refus sans photo. Pour « Envoyer preuve photo », dans Body → form-data → `photos`, sélectionner une seule image JPEG/PNG de test (≤8 Mo, autorisée et pertinente pour le défi) ; Gemini peut accepter ou refuser. Vérifier la décision métier et les photos. En cas de refus, ne pas considérer la progression comme validée. Clé Gemini valide requise pour une acceptation.

### Stock et inscription (dossiers 11 et 12)

Le test stock sélectionne un produit du partenaire, ajoute une unité puis remet la quantité initiale. Exécuter sans achats concurrents, activer `allowStock=true`, conserver `oldQuantity` et `partnerStockId` jusqu'à la restauration ; en cas d'interruption envoyer manuellement « Restaurer quantité initiale ». Pour l'inscription, activer `allowRegistration=true` et saisir une valeur privée de 8 caractères minimum dans `registrationPassword` ; un compte jetable est conservé. Dans le CRUD produit, ne pas redémarrer les services avant suppression du produit temporaire (les initialiseurs de stock pourraient créer une ligne supplémentaire). Le test paiement inclut la lecture et validation ADMIN de la commande créée.

### gRPC natif

Voir [GRPC.md](GRPC.md). Les requêtes HTTP/SOAP sont importables en collection v2.1 ; pour gRPC créer des requêtes natives Postman via les `.proto` ou utiliser les commandes grpcurl indiquées. Ce format hybride satisfait l'alternative « collection Postman ou scripts curl/grpcurl » de l'énoncé, sans prétendre que le JSON HTTP contient des RPC natives.

### Trace de recette

Exporter les résultats du Runner (sans secrets), noter la date, le commit, le cas, le statut attendu/obtenu et les incidents. Ne pas archiver d'identifiants ni de photos privées dans Git. La présence des requêtes ne vaut pas validation effective.
