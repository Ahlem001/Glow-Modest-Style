package tn.iit.glow.planner.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.glow.planner.dto.GenerateLookRequest;
import tn.iit.glow.planner.dto.PlanResponse;
import tn.iit.glow.planner.service.PlanGenerationService;

import java.net.URI;

/** API REST du Look & Routine Planner - voir contracts/openapi/planner-service.yaml */
@RestController
@RequestMapping("/api/v1/plans")
@Validated
@Tag(name = "Plans", description = "Generation et consultation des looks / routines")
public class PlanController {

    private final PlanGenerationService planService;

    public PlanController(PlanGenerationService planService) {
        this.planService = planService;
    }

    @PostMapping("/generate")
    @Operation(summary = "Generer un look et une routine personnalises")
    public ResponseEntity<PlanResponse> generate(@Valid @RequestBody GenerateLookRequest request) {
        PlanResponse plan = planService.generate(request);
        return ResponseEntity.created(URI.create("/api/v1/plans/" + plan.id())).body(plan);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Recuperer un plan sauvegarde")
    public PlanResponse getPlan(@PathVariable @Min(value = 1, message = "id doit etre superieur a 0") Long id) {
        return planService.getPlan(id);
    }
}
