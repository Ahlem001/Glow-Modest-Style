package tn.iit.glow.planner.model;

import java.math.BigDecimal;

/** Produit candidat classe (venant de Recommendation, ou du Catalog en mode fallback). */
public record Candidate(
        String productId,
        String name,
        ProductCategory category,
        String brand,
        BigDecimal price,
        String imageUrl,
        int rank,
        Double score,
        boolean alternative) {
}
