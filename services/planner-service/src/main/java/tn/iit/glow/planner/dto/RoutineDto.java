package tn.iit.glow.planner.dto;

import tn.iit.glow.planner.model.RoutineType;

import java.util.List;

public record RoutineDto(Long id, RoutineType type, String title, List<RoutineStepDto> steps) {
}
