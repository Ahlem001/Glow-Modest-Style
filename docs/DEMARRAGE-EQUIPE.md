# Premier lancement — toute l’équipe

Chaque ZIP individuel est une contribution à intégrer dans le dépôt commun, pas une application autonome. Pour tester avant les fusions, utiliser le ZIP complet `Glow-Modest-Style-GitHub-Final-SOAP.zip` dans un dossier de test séparé. Après les sept PR, utiliser le dépôt Git synchronisé avec main. Ne pas lancer deux copies simultanément sur le même PC (ports et noms de conteneurs fixes).

## Prérequis Ubuntu
Docker Engine + Compose v2, Bash, Python 3, unzip, Git, connexion Internet. Maven et JDK 21 (Catalog requiert 21, les autres POM Java 17), Node.js pour les tests locaux. Postman Desktop pour les tests manuels. Vérifier avec `docker version`, `docker compose version`, `python3 --version`, `git --version`.

## Installation neuve (aucun volume Glow antérieur)
Télécharger le ZIP complet dans Téléchargements, puis :
```bash
ZIP="$HOME/Téléchargements/Glow-Modest-Style-GitHub-Final-SOAP.zip"
DEST="$HOME/Bureau/Glow-SOA-SOAP-$(date +%Y%m%d-%H%M%S)"
unzip -tq "$ZIP" && mkdir -m 700 "$DEST" && unzip -q "$ZIP" -d "$DEST" && cd "$DEST/Glow-Modest-Style-main"
```
Après vérification de `pwd` :
```bash
bash scripts/init-env.sh
bash scripts/prepare-demo-accounts.sh
chmod 600 .env
nano .env
```
Dans nano, renseigner `GEMINI_API_KEY` et `OPENAI_API_KEY` avec vos propres clés autorisées (facultatives pour le démarrage ; laisser vides si non disponibles). Conserver les modèles et les mots de passe générés. Ctrl+O, Entrée, Ctrl+X. Le script des comptes affiche les six identifiants et mots de passe locaux à conserver en privé. ADMIN_EMAIL et ADMIN_PASSWORD se trouvent dans `.env` ; ne jamais partager ces valeurs. Les comptes ne sont créés qu’au démarrage et les comptes existants gardent leur mot de passe. Les clés peuvent être nécessaires pour les fonctionnalités IA, selon l’accès au modèle.
```bash
docker compose config --quiet
python3 scripts/verify-soap-contract.py
COMPOSE_PARALLEL_LIMIT=1 docker compose build
COMPOSE_PARALLEL_LIMIT=1 docker compose up -d --no-build --wait --wait-timeout 300
docker compose ps
```
Attendu : 17 conteneurs, six bases PostgreSQL ; aucun résultat de build n’est garanti avant exécution. En cas de build ou de démarrage en échec, ne pas poursuivre les tests, consulter `docker compose logs --tail=100 NOM_SERVICE`.
```bash
python3 scripts/verify-soap-contract.py --live
xdg-open http://localhost:3000
xdg-open http://localhost:8087/swagger-ui.html
```
Aucune saisie interactive pour les commandes Docker si droits Docker déjà configurés. Ne jamais publier `.env`, les tokens ou les logs contenant des identifiants.

## Installation existante
Conserver le `.env` réel, les mots de passe de base et le nom de projet Compose utilisés précédemment, ainsi que l’éventuel fichier override. Sauvegarder les six bases et les images persistantes avant la migration. Ne pas réinitialiser les comptes ou supprimer des volumes. Pour Mariem, le nom existant est `glow-modest-style-main` ; réutiliser sa fonction `glow` avec le fichier override habituel si présent. Refaire le build puis `glow up -d --no-build --wait --wait-timeout 300`. Ne pas exécuter `prepare-demo-accounts.sh` sur la base existante sauf demande explicite.

## Vérification SOAP obligatoire
```bash
python3 scripts/verify-soap-contract.py
mvn -f services/partner-store-service/pom.xml -Dtest=PartnerWsdlContractTest,PartnerSoapIntegrationTest test
python3 scripts/verify-soap-contract.py --live
```
Le dernier contrôle demande le WSDL live et vérifie deux SOAP Faults Client HTTP 500, sans écriture. Les deux opérations doivent déclarer leur message, portType Fault et binding SOAP literal. Le réexport `bash scripts/export-contracts.sh` refuse un WSDL incomplet. Après export, reconstruire la Gateway pour servir les OpenAPI actualisés. Ne pas déclarer validés des tests non exécutés.

## Recette par responsable (après lancement du projet complet)
| Responsable | Swagger / Postman / tests Maven |
|---|---|
| Amina | http://localhost:8081/swagger-ui.html ; Postman 01, 03 ; `mvn -f services/profile-service/pom.xml verify` (Docker pour Testcontainers) |
| Mariem | http://localhost:8082/swagger-ui.html ; Postman 02, 05 et CRUD 07 opt-in ; Assistant gRPC 9091 ; `mvn -f services/catalog-service/pom.xml test` puis `mvn -f services/assistant-service/pom.xml test` (JDK 21) |
| Ahlem | http://localhost:8086/ws/partnerStore.wsdl ; Swagger 8086 ; Postman 04, puis 09/11 sur base de test ; test SOAP ci-dessus ; `mvn -f services/partner-store-service/pom.xml test` ; Pact selon docs/BONUS.md |
| Molka | gRPC 9090, RankProducts et StreamRecommendations ; `mvn -f services/recommendation-service/pom.xml test` |
| Hadil | Swagger 8085 ; gRPC 9093 ; Postman 05, 07 (opt-in) ; `mvn -f services/favorites-feedback-service/pom.xml test` puis `mvn -f services/beauty-scanner-service/pom.xml test` |
| Amal | site 3000, Swagger 8083/8094 ; Postman 06, 08, 10 (écritures sur base de test) ; `mvn -f services/planner-service/pom.xml test` puis `mvn -f services/glow-challenges-service/pom.xml test` ; `cd frontend && npm ci && npm run test:navigation && npm run build` ; mobile selon mobile/README.md |
| Tasnime | Swagger 8087 ; Postman 00, 03 ; `mvn -f api-gateway/pom.xml test` ; export des contrats et recette finale complète |

Importer les deux JSON `tests/postman/` et renseigner les six valeurs dans l'ordre indiqué dans son README. Pour gRPC natif suivre `tests/postman/GRPC.md`. Les scénarios mutatifs sont opt-in et à exécuter sur une base de test. Les commandes et URLs supposent que les services sont actifs. Voir aussi `README.md`, `docs/BONUS.md`, `docs/ETAT_VALIDATION.md`.
