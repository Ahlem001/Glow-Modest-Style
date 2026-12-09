# État de validation de la livraison

Le ZIP final a été inspecté et nettoyé. Les contrôles de structure, syntaxe et cohérence sont détaillés dans `docs/CONTROLES-LIVRAISON.md`. Ils ne constituent pas un résultat d'exécution Docker ou Maven. Les résultats obtenus sur des archives antérieures ne prouvent pas la version actuelle.

| Contrôle à effectuer sur la livraison | Preuve attendue |
|---|---|
| Installation sur machine neuve | 17 services healthy, données initiales et images visibles |
| REST / Swagger | 7 UI/docs accessibles, JWT et requêtes avec codes attendus |
| Postman | Rapport de recette des dossiers exécutés, sans secrets |
| SOAP / gRPC | Deux opérations + Fault ; unaire + streaming + statut d'erreur |
| Panne simulée | Planner COMPLETE → PARTIAL → COMPLETE et logs de retry |
| Tests Java et frontend | Rapports Maven, tests de navigation et build |
| Bonus | JWT, Pact provider et Testcontainers démontrés |
| Mobile | Typecheck, Expo Doctor et recette sur téléphone/émulateur |
| Git | Contributions authentiques de chaque membre et accès enseignante |

Ne pas présenter un test non exécuté comme réussi. Les clés API, quotas, connectivité, disponibilité d'Open Beauty Facts et données de test influencent la recette. Les scores de beauté sont des heuristiques non médicales. Le rapport et la présentation ne sont pas inclus.
