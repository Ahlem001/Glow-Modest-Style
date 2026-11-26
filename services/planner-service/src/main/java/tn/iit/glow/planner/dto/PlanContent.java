package tn.iit.glow.planner.dto;

import java.util.List;

/** Partie "resultat" d'un plan, stockee en JSON dans planner_db. */
public record PlanContent(List<LookDto> looks, List<RoutineDto> routines, List<String> warnings) {
}
