package tn.iit.glow.planner.dto;

import tn.iit.glow.planner.model.Occasion;
import tn.iit.glow.planner.model.PlanStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Reponse de POST /generate et GET /{id} (schema PlanResponse du contrat). */
public record PlanResponse(
        Long id,
        Long profileId,
        Occasion occasion,
        BigDecimal budget,
        PlanStatus status,
        Instant createdAt,
        List<LookDto> looks,
        List<RoutineDto> routines,
        List<String> warnings) {
}
