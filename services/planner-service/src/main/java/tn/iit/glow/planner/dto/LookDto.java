package tn.iit.glow.planner.dto;

import java.math.BigDecimal;
import java.util.List;

public record LookDto(
        Long id,
        String title,
        String description,
        BigDecimal totalPrice,
        boolean withinBudget,
        List<LookItemDto> items) {
}
