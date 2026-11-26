package tn.iit.glow.planner.dto;

import tn.iit.glow.planner.model.AvailabilityStatus;

import java.time.Instant;

public record AvailabilityDto(AvailabilityStatus status, Integer quantity, Instant checkedAt) {
}
