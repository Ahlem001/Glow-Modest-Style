package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

/** Un service appele a depasse le timeout / la deadline. */
public class UpstreamTimeoutException extends PlannerException {
    public UpstreamTimeoutException(String serviceName) {
        super(HttpStatus.GATEWAY_TIMEOUT, "UPSTREAM_TIMEOUT", serviceName + " n'a pas repondu a temps");
    }
}
