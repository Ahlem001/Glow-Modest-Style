# Recette gRPC native

Depuis la racine du projet, backend démarré. Dans Postman Desktop → New → gRPC, saisir l'adresse indiquée, désactiver TLS pour le réseau local et importer le fichier `.proto` de `contracts/grpc/.../v1/`. Choisir la méthode, coller le JSON après `-d` puis Invoke ; une requête streaming doit afficher plusieurs messages puis se terminer. Sauvegarder les requêtes dans une collection multi-protocoles si souhaité. Les commandes équivalentes ci-dessous sont utilisables indépendamment de Postman.

## Recommendation — 9090

```bash
grpcurl -plaintext -max-time 30 -import-path contracts/grpc/recommendation/v1 -proto recommendation.proto -d '{"criteria":{"style":"casual","max_budget":200},"limit":3}' localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts
grpcurl -plaintext -max-time 30 -import-path contracts/grpc/recommendation/v1 -proto recommendation.proto -d '{"criteria":{"style":"casual","max_budget":200},"limit":3}' localhost:9090 glow.recommendation.v1.RecommendationService/StreamRecommendations
grpcurl -plaintext -max-time 10 -import-path contracts/grpc/recommendation/v1 -proto recommendation.proto -d '{}' localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts
```
Attendu : classement, flux de recommandations, puis `InvalidArgument` (troisième appel doit échouer). Le budget, la disponibilité et les quotas peuvent influencer le résultat. La deadline côté client est exercée par les tests Java et les délais `-max-time` du client manuel.

## Assistant — 9091

```bash
grpcurl -plaintext -max-time 90 -import-path contracts/grpc/assistant/v1 -proto glow_assistant.proto -d '{"userId":"soa-test","message":"Propose un look modeste beige","language":"fr"}' localhost:9091 glow.assistant.v1.GlowAssistantService/Chat
grpcurl -plaintext -max-time 90 -import-path contracts/grpc/assistant/v1 -proto glow_assistant.proto -d '{"userId":"soa-test","message":"Un look pour le travail","language":"fr"}' localhost:9091 glow.assistant.v1.GlowAssistantService/StreamChat
```
Attendu : réponse non vide et flux de texte ; vérifier `engine` (Gemini ou repli). Quotas externes possibles.

## Beauty Scanner — 9093

```bash
grpcurl -plaintext -max-time 20 -import-path contracts/grpc/beauty-scanner/v1 -proto beauty_scanner.proto -d '{"productName":"Test serum","ingredients":["Aqua","Glycerin","Niacinamide"],"skinType":"sensitive"}' localhost:9093 glow.beautyscanner.v1.BeautyScannerService/AnalyzeProduct
grpcurl -plaintext -max-time 20 -import-path contracts/grpc/beauty-scanner/v1 -proto beauty_scanner.proto -d '{"ingredients":["Aqua","Glycerin","Parfum"]}' localhost:9093 glow.beautyscanner.v1.BeautyScannerService/StreamIngredientAnalysis
grpcurl -plaintext -max-time 10 -import-path contracts/grpc/beauty-scanner/v1 -proto beauty_scanner.proto -d '{}' localhost:9093 glow.beautyscanner.v1.BeautyScannerService/AnalyzeProduct
```
Attendu : trois analyses avec disclaimer, trois messages du flux, puis `InvalidArgument`. Pour Open Beauty Facts, remplacer le corps par `{"barcode":"3560070791460","skinType":"sensitive"}` ; la présence du produit dans la base externe est variable. Les champs 8–10 sont `brand`, `category`, `image_url` (ajout compatible).

## Glow Challenges — 9094

```bash
grpcurl -plaintext -max-time 15 -import-path contracts/grpc/glow-challenges/v1 -proto glow_challenges.proto -d '{"userId":"soa-test"}' localhost:9094 glow.challenges.v1.GlowChallengesService/ListActiveChallenges
grpcurl -plaintext -max-time 15 -import-path contracts/grpc/glow-challenges/v1 -proto glow_challenges.proto -d '{"userId":"soa-test"}' localhost:9094 glow.challenges.v1.GlowChallengesService/GetMyRewards
grpcurl -plaintext -max-time 15 -import-path contracts/grpc/glow-challenges/v1 -proto glow_challenges.proto -d '{"limit":10}' localhost:9094 glow.challenges.v1.GlowChallengesService/StreamLeaderboard
```
Attendu : défis actifs, récompenses et classement streaming (peut être vide sur une base neuve). Les mutations et preuves photo sont testées via Postman REST, avec JWT. Les ports directs sont réservés au développement local ; le mobile et le navigateur passent par Gateway.

### Client streaming — SubmitPhotos

Le RPC `SubmitPhotos` reçoit jusqu'à trois messages et retourne une seule `ParticipationResponse` à la fermeture du flux client. Chaque message est un `SubmitProgressRequest` contenant exactement une photo, `progressIncrement: 1`, le même `userId`, `challengeId` et `proofNote`. Le défi budget reste limité à une photo. Dans Postman gRPC, choisir `SubmitPhotos`, envoyer une à trois preuves JPEG/PNG encodées en base64 dans `photos[0].content`, puis cliquer sur End/half-close. Les ports directs sont réservés au développement local ; ne pas utiliser un identifiant arbitraire sur un environnement partagé.

Pour la démonstration authentifiée, utiliser le navigateur : compte client de test, défi beige ou hijab non terminé, sélectionner trois tenues distinctes (ou le nombre d'étapes restantes), puis envoyer. Le Gateway reçoit un multipart, ouvre un unique RPC client-streaming et transmet une photo par message. La réponse arrive après la validation Gemini de tout le lot. Si une preuve est refusée, aucune étape de ce lot n'est enregistrée. Le coupon n'est débloqué qu'à la fin du défi. Aucun retry automatique de cette mutation.
