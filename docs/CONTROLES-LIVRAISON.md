# Contrôles de préparation de la livraison

Audit statique réalisé le 8 décembre 2026 sur `Glow-Modest-Style-Finale.zip` et `Glow-Modest-Style-Mobile.zip`, par comparaison avec l'énoncé SOA. Ce fichier distingue les contrôles réellement effectués et les validations d'exécution restantes.

| Contrôle réalisé | Résultat |
|---|---|
| Archives sources | Intégrité ZIP vérifiée |
| Configuration Compose | YAML lisible, 17 services, 17 healthchecks, 7 volumes, 11 Dockerfiles à deux étapes |
| Sources frontend | 35 vérifications de logique réussies, 42 fichiers TS/TSX vérifiés syntaxiquement |
| Sources mobile | 3 fichiers TS/TSX transpilés sans erreur syntaxique (pas un typecheck complet) |
| Tests Java | 55 méthodes annotées `@Test`, dont 3 ajoutées pour Beauty Scanner ; non exécutées ici |
| Postman | 93 requêtes HTTP/SOAP/Swagger ; 157 scripts JS analysés syntaxiquement ; corps JSON vérifiés après substitution factice ; pas d'exécution réseau |
| Contrats REST | 7 instantanés OpenAPI et 6 documents adaptés à la Gateway ; références JSON locales résolues |
| Contrats SOAP | XSD compilé avec lxml, WSDL XML lisible |
| Contrats gRPC | 4 contrats v1, copies de service/consommateur cohérentes hors commentaires et espaces |
| Images | 188 chemins statiques distincts référencés dans les migrations correspondent à des fichiers publics |
| Documentation | Liens Markdown relatifs contrôlés ; fichiers de configuration JSON/YAML et scripts Python/Bash analysés |
| Sécurité et dépôt | Aucun `.env` réel, sauvegarde de code, fichier target, node_modules, clé API détectée par motifs usuels dans les sources textuelles ; .env.example et contrat Pact visibles par Git |

Les clés éventuellement partagées dans les archives sources doivent être renouvelées. Une recherche de motifs ne remplace pas une analyse de secrets de l'historique Git. Les valeurs factices destinées aux tests sont distinctes des clés de production.

## Limites

Docker, Maven et les dépendances npm/Expo installées ne sont pas disponibles dans l'environnement d'audit. Aucune nouvelle compilation Java, exécution complète des suites Maven, recette Postman/Swagger, installation sur une machine neuve, vérification live des API externes ou lancement mobile n'a été effectuée. Les tests de démarrage précédents ne garantissent pas cette livraison. Refaire ces validations selon `README.md` et `ETAT_VALIDATION.md`. Les versions et migrations métier d'origine ont été conservées ; les adaptations portent sur la documentation, les contrats, les tests, les healthchecks, les champs Beauty Scanner et la connexion du mobile. Les fichiers Swagger embarqués sont des instantanés, à réexporter après lancement.

## Complément SOAP — répartition finale
Le WSDL initial ne déclarait pas explicitement les Faults. Le XSD, son instantané WSDL, le résolveur et les tests ont été complétés. Le schéma et les références des deux opérations ont été vérifiés statiquement ; une méthode de test Java supplémentaire est présente (56 au total si le décompte initial de 55 est conservé). Les assertions Postman SOAP ont été renforcées. Le WSDL dynamique et les tests Maven/HTTP doivent être exécutés avant la fusion du service.

### Contrôle renforcé SOAP
93 requêtes Postman, dont deux erreurs SOAP distinctes. Le validateur Python contrôle le WSDL statique et, en option, le WSDL et les Faults live. Le réexport est protégé contre la disparition des déclarations. Les vérifications HTTP et Maven sont à effectuer sur la machine Docker.
