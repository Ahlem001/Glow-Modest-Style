package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

/** Recommendation a repondu NOT_FOUND : aucun produit a classer (pas une panne). */
public class NoRankedProductsException extends PlannerException {
    public NoRankedProductsException() {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "NO_CANDIDATE_PRODUCTS",
                "Le Recommendation Service n'a trouve aucun produit a classer");
    }
}
