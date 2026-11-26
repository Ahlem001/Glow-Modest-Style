package tn.iit.glow.planner.exception;

import org.springframework.http.HttpStatus;

public class ProfileNotFoundException extends PlannerException {
    public ProfileNotFoundException(Long id) {
        super(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profil " + id + " introuvable");
    }
}
