package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

/** Un service appele est indisponible (erreur reseau, 5xx, circuit breaker ouvert). */
public class UpstreamUnavailableException extends PlannerException {
    public UpstreamUnavailableException(String code, String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, code, message);
    }
}
