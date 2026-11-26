package tn.iit.glow.planner.model;

import java.math.BigDecimal;
import java.util.List;

/** Criteres envoyes au Recommendation Service. */
public record SearchCriteria(String style, List<String> colors, String occasion, BigDecimal maxBudget) {
}
