# Contrats gRPC

Quatre services actifs : Recommendation 9090, Assistant 9091, Beauty Scanner 9093, Glow Challenges 9094. Contrats v1 dans `contracts/grpc/`. Voir [recette native](../../tests/postman/GRPC.md). Beauty Scanner ajoute les champs 8–10 sans renuméroter les champs historiques ; les copies du contrat sont synchronisées. Le mobile passe par Gateway, pas par les ports gRPC.
