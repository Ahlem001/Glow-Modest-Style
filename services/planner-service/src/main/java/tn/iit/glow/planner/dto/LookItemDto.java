package tn.iit.glow.planner.dto;

import tn.iit.glow.planner.model.ProductCategory;

import java.math.BigDecimal;

public record LookItemDto(
        String productId,
        String name,
        ProductCategory category,
        String brand,
        BigDecimal price,
        String imageUrl,
        int rank,
        Double score,
        boolean alternative,
        String replacesProductId,
        AvailabilityDto availability) {
}
