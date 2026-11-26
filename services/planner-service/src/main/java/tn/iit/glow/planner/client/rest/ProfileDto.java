package tn.iit.glow.planner.client.rest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** Reponse de GET /api/profiles/{id} (Profile Service - Amina). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProfileDto(Long id, String fullName, String stylePreference, String favoriteColors, BigDecimal budget) {
}
