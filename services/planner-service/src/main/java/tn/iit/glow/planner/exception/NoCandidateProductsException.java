package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

public class NoCandidateProductsException extends PlannerException {
    public NoCandidateProductsException() {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "NO_CANDIDATE_PRODUCTS",
                "Aucun produit ne correspond aux criteres (budget, categories)");
    }
}
