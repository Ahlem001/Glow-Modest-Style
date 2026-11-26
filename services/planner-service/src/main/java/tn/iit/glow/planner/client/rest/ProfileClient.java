package tn.iit.glow.planner.client.rest;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tn.iit.glow.planner.exception.ProfileNotFoundException;

/** Client REST vers le Profile Service (critique : sans profil, pas de generation). */
public class ProfileClient {

    private static final Logger log = LoggerFactory.getLogger(ProfileClient.class);
    private static final String SERVICE = "Profile Service";

    private final RestClient restClient;

    public ProfileClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @CircuitBreaker(name = "profileService", fallbackMethod = "getProfileFallback")
    public ProfileDto getProfile(Long profileId) {
        try {
            ProfileDto profile = restClient.get()
                    .uri("/api/profiles/{id}", profileId)
                    .retrieve()
                    .body(ProfileDto.class);
            if (profile == null) {
                throw new ProfileNotFoundException(profileId);
            }
            return profile;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProfileNotFoundException(profileId);
        }
    }

    private ProfileDto getProfileFallback(Long profileId, Throwable error) {
        log.warn("Appel {} en echec pour le profil {} : {}", SERVICE, profileId, error.toString());
        throw RestErrors.toPlannerException(error, SERVICE, "PROFILE_UNAVAILABLE");
    }
}
