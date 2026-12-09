# Glow Challenges Service

## Responsabilité
Défis, participation photo, validation Gemini et coupons de réduction. Les points servent uniquement au classement. Les anciennes données de badges sont conservées pour compatibilité, sans nouvel octroi ni privilège.

Chaque défi hebdomadaire terminé donne un coupon panier personnel : Beige Week 10 %, One Hijab, Three Looks 20 %, Budget Challenge 30 %. Les coupons historiques par produit restent valides selon leurs conditions. Aucun thème, cadre ou statut spécial n’est débloqué. Le Partner Store vérifie les coupons au paiement.

| Élément | Valeur |
|---|---|
| Protocole et port | gRPC 9094, REST/Actuator 8094 |
| Stockage | glow_challenges |
| Nom Compose | `glow-challenges-service` |

## Contrat et opérations
`ListActiveChallenges`, `JoinChallenge`, `SubmitProgress`, `StreamLeaderboard` ; Gateway `/api/v1/challenges/**`, `/api/v1/benefits/{userId}`.

## Dépendances et configuration
PostgreSQL, Gemini, Profile et Catalog ; une preuve JPEG/PNG ≤8 Mo par étape.
Les variables sont injectées par le Compose racine depuis `.env` ; aucun secret dans Git. Les routes publiques passent par Gateway. Voir [architecture](../../docs/architecture/API.md) et [contrats](../../contracts/openapi/README.md).

## Lancement et tests
Depuis la racine :
```bash
docker compose up -d --build glow-challenges-service
docker compose logs --tail=80 glow-challenges-service
mvn -f services/glow-challenges-service/pom.xml verify
```
Tests métier, photo et récompenses ; Postman avec consentement et compte test. Voir [Postman](../../tests/postman/README.md) et [gRPC](../../tests/postman/GRPC.md). Les tests d'écriture doivent utiliser des données isolées.

### Client streaming des preuves photo

`SubmitPhotos(stream SubmitProgressRequest) returns (ParticipationResponse)` reçoit une photo JPEG/PNG (8 Mio maximum) par message, jusqu'à trois photos et sans dépasser les étapes restantes. Le défi budget reste limité à une photo, car chaque tenue a sa propre sélection d'articles. Les messages gardent le même utilisateur, défi et note ; `progress_increment=1` par message. Le Gateway ouvre un AsyncStub, envoie les messages avec `onNext`, ferme l'envoi avec `onCompleted` puis reçoit un seul résultat. Gemini valide chaque photo, y compris par comparaison avec les précédentes ; toute la progression du lot est enregistrée dans une transaction uniquement si toutes sont acceptées. Pas de modification du schéma ni des coupons. Le RPC unary `SubmitProgress` reste disponible. Deadline du flux : 60 s pour une photo, 110 s pour plusieurs.
