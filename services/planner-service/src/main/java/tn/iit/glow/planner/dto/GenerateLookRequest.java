package tn.iit.glow.planner.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.iit.glow.planner.model.Occasion;
import tn.iit.glow.planner.model.ProductCategory;
import tn.iit.glow.planner.model.RoutineType;

import java.math.BigDecimal;
import java.util.List;

/** Corps de POST /api/v1/plans/generate (schema GenerateLookRequest du contrat). */
public record GenerateLookRequest(
        @NotNull(message = "profileId est obligatoire")
        @Positive(message = "profileId doit etre superieur a 0")
        Long profileId,

        @NotNull(message = "occasion est obligatoire")
        Occasion occasion,

        @NotNull(message = "budget est obligatoire")
        @DecimalMin(value = "0", inclusive = false, message = "budget doit etre superieur a 0")
        @DecimalMax(value = "10000", message = "budget ne doit pas depasser 10000")
        BigDecimal budget,

        @Size(max = 50, message = "style ne doit pas depasser 50 caracteres")
        String style,

        @Size(max = 10, message = "10 couleurs maximum")
        List<@Size(max = 30, message = "une couleur ne doit pas depasser 30 caracteres") String> preferredColors,

        List<ProductCategory> categories,

        Boolean includeRoutine,

        List<RoutineType> routineTypes) {
}
