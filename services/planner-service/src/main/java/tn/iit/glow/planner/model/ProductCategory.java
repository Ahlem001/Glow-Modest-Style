package tn.iit.glow.planner.model;

import java.util.Locale;
import java.util.Optional;

public enum ProductCategory {
    HIJAB, CLOTHING, MAKEUP, SKINCARE;

    /** Convertit une categorie texte (Catalog ou Recommendation) en categorie du Planner. */
    public static Optional<ProductCategory> from(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String v = value.trim().toLowerCase(Locale.ROOT);
        return switch (v) {
            case "hijab", "hijabs" -> Optional.of(HIJAB);
            case "clothing", "clothes", "vetement", "vetements", "abaya", "robe" -> Optional.of(CLOTHING);
            case "makeup", "maquillage" -> Optional.of(MAKEUP);
            case "skincare", "soin", "soins" -> Optional.of(SKINCARE);
            default -> Optional.empty();
        };
    }
}
