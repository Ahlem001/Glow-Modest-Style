package tn.iit.glow.planner.client.rest;

import org.springframework.web.client.ResourceAccessException;
import tn.iit.glow.planner.exception.PlannerException;
import tn.iit.glow.planner.exception.UpstreamTimeoutException;
import tn.iit.glow.planner.exception.UpstreamUnavailableException;

import java.net.SocketTimeoutException;

/** Conversion des erreurs techniques REST en erreurs metier du Planner. */
final class RestErrors {

    private RestErrors() {
    }

    static PlannerException toPlannerException(Throwable error, String serviceName, String unavailableCode) {
        if (error instanceof PlannerException plannerException) {
            return plannerException;
        }
        if (error instanceof ResourceAccessException && error.getCause() instanceof SocketTimeoutException) {
            return new UpstreamTimeoutException(serviceName);
        }
        return new UpstreamUnavailableException(unavailableCode, serviceName + " est temporairement indisponible");
    }
}
