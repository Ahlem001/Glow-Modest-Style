package tn.iit.glow.planner.api;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.glow.planner.service.PlannerService;

@RestController
@RequestMapping("/api/v1/plans")
public class PlannerController {
    private final PlannerService plannerService;

    public PlannerController(PlannerService plannerService) {
        this.plannerService = plannerService;
    }

    @PostMapping("/generate")
    public ResponseEntity<PlanResponse> generate(@Valid @RequestBody GeneratePlanRequest request) {
        PlanResponse plan = plannerService.generate(request);
        return ResponseEntity.created(URI.create("/api/v1/plans/" + plan.id())).body(plan);
    }

    @GetMapping("/{id}")
    public PlanResponse getById(@PathVariable Long id) {
        return plannerService.getById(id);
    }
}
