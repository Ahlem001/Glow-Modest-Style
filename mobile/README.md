# Glow & Modest Style — Mobile Expo

Client Android/iOS React Native, indépendant des 17 conteneurs. REST via Nginx/Gateway ; pas de clé Gemini/OpenAI dans le client. JWT conservé dans SecureStore. Connexion/inscription CLIENT, catalogue paginé, favoris, planner, scanner EAN/INCI via backend, assistant, défis (lecture et inscription), stock SOAP. La progression photo nécessite encore le web. Les images raster relatives sont résolues via le serveur web ; les SVG ne sont pas affichés par `Image` natif et utilisent un placeholder.

## Démarrage

Depuis la racine, backend healthy : `docker compose ps`. Node.js 22.13+ et npm, téléphone Android/iOS avec Expo Go compatible SDK déclaré dans `package.json` ([expo.dev/go](https://expo.dev/go)). Sur un PC 8 Gio, préférer le téléphone à l'émulateur. Même Wi-Fi, réseau de confiance. Ne pas exposer les ports DB ou Gateway ; utiliser le port web 3000 déjà publié.

```bash
cd mobile
cp .env.example .env
npm install
npx expo install --fix
npx expo-doctor@latest
npm run typecheck
```

`npm install` génère le lockfile absent de l'archive mobile originale. Vérifier les versions avec Expo Doctor ; elles n'ont pas été modifiées dans cette livraison. Si Expo Go ne prend pas en charge le SDK, installer la version compatible sur Android ou créer un development build. Pour un iPhone, suivre les instructions Expo Go de connexion au même compte si nécessaire.

Pour un téléphone physique, obtenir l'IP LAN du PC avec `hostname -I` et choisir l'adresse Wi-Fi (pas l'adresse Docker). Dans `mobile/.env`, mettre par exemple `EXPO_PUBLIC_API_BASE_URL=http://192.168.1.8:3000` en remplaçant l'adresse par celle réellement affichée. Depuis le navigateur du téléphone, vérifier `http://IP_DU_PC:3000/api/v1/catalog/products?size=1` avant Expo. Pour émulateur Android : `http://10.0.2.2:3000` ; iOS Simulator sur macOS : `http://127.0.0.1:3000`.

```bash
npx expo start --lan
```

Scanner le QR avec Expo Go (Android) ou caméra (iOS). Appuyer `a` uniquement si un émulateur Android est démarré. `Ctrl+C` arrête Metro, pas Docker. L'URL backend ne doit pas être localhost sur téléphone physique. En cas de blocage, vérifier le réseau, le pare-feu et la compatibilité SDK. `--tunnel` ne rend pas l'API locale accessible depuis un autre réseau.

## Recette

Utiliser un compte CLIENT existant ou en créer un de test. Voir [MOBILE_TEST_PLAN.md](MOBILE_TEST_PLAN.md). Tester le catalogue, la session persistée, les favoris, le planner (budget ≥150 DT), le scanner avec `3700000000017` ou un code externe, l'assistant, les défis et le stock. Une photo de preuve est à envoyer dans la version web. Le mobile ne doit pas appeler directement les services gRPC ; `profile-{id}` est transmis aux services qui l'exigent. Les fonctionnalités et dépendances Expo n'ont pas été exécutées ici : valider sur appareil avant livraison.

Les coupons de réduction personnels (10 %, 20 %, 30 % selon le défi terminé) sont consultables dans Challenges. Le paiement et la validation des preuves photo restent disponibles sur le site web.
