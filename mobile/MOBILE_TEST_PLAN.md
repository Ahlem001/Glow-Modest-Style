# Plan de tests fonctionnels — Mobile

| N° | Écran | Action | Résultat attendu |
|---|---|---|---|
| M01 | Auth | Connexion avec compte CLIENT valide | JWT reçu, espace mobile affiché |
| M02 | Auth | Mot de passe erroné | Message d'erreur, pas de session créée |
| M03 | Auth | Inscription avec e-mail neuf | Compte créé et session enregistrée |
| M04 | Boutique | Chargement de la boutique | Toutes les pages de produits chargées ; images raster accessibles, SVG placeholder |
| M05 | Boutique | Recherche par nom/marque | Résultats filtrés |
| M06 | Favoris | Ajouter puis retirer un produit | La liste serveur est mise à jour |
| M07 | Planner | Budget inférieur à 150 | Validation côté mobile |
| M08 | Planner | Générer avec budget >= 150 | Plan reçu et articles affichés |
| M09 | Beauty Scanner | Scanner EAN valide | Code détecté puis analyse reçue |
| M10 | Beauty Scanner | Code non trouvé (si API externe accessible) | Erreur Not Found présentée clairement |
| M11 | Challenges | Lister et rejoindre un défi | Participation confirmée ; progression photo via site web |
| M12 | Assistant | Envoyer une question | Réponse de l'assistant affichée |
| M13 | Partenaire | Vérifier le stock d'un produit | Réponse SOAP disponible/inconnue |
| M14 | Session | Fermer puis rouvrir l'app | JWT restauré depuis SecureStore |
| M15 | Session | Se déconnecter | Token supprimé et écran login affiché |
