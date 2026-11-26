package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

/** Exception metier du Planner : porte le statut HTTP et le code d'erreur du contrat OpenAPI. */
public class PlannerException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public PlannerException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
