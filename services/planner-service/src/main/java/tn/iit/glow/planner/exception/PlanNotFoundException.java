package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

public class PlanNotFoundException extends PlannerException {
    public PlanNotFoundException(Long id) {
        super(HttpStatus.NOT_FOUND, "PLAN_NOT_FOUND", "Plan " + id + " introuvable");
    }
}
