package tn.iit.glow.planner.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.glow.planner.dto.PlanResponse;
import tn.iit.glow.planner.exception.PlanNotFoundException;
import tn.iit.glow.planner.exception.UpstreamUnavailableException;
import tn.iit.glow.planner.model.Occasion;
import tn.iit.glow.planner.model.PlanStatus;
import tn.iit.glow.planner.service.PlanGenerationService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlanController.class)
class PlanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlanGenerationService planService;

    private static PlanResponse samplePlan() {
        return new PlanResponse(42L, 1L, Occasion.WEDDING, new BigDecimal("150"), PlanStatus.COMPLETE,
                Instant.parse("2026-11-25T10:00:00Z"), List.of(), List.of(), List.of());
    }

    @Test
    void generateReturns201WithLocation() throws Exception {
        when(planService.generate(any())).thenReturn(samplePlan());

        mockMvc.perform(post("/api/v1/plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"profileId": 1, "occasion": "WEDDING", "budget": 150}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/plans/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.status").value("COMPLETE"));
    }

    @Test
    void generateRejectsMissingAndInvalidFields() throws Exception {
        mockMvc.perform(post("/api/v1/plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"profileId": 1, "budget": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void generateRejectsUnknownOccasion() throws Exception {
        mockMvc.perform(post("/api/v1/plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"profileId": 1, "occasion": "BEACH", "budget": 100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void generateReturns503WhenCatalogIsDown() throws Exception {
        when(planService.generate(any()))
                .thenThrow(new UpstreamUnavailableException("CATALOG_UNAVAILABLE", "Catalog Service est indisponible"));

        mockMvc.perform(post("/api/v1/plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"profileId": 1, "occasion": "DAILY", "budget": 100}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("CATALOG_UNAVAILABLE"));
    }

    @Test
    void getReturnsPlan() throws Exception {
        when(planService.getPlan(42L)).thenReturn(samplePlan());

        mockMvc.perform(get("/api/v1/plans/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(1));
    }

    @Test
    void getUnknownPlanReturns404() throws Exception {
        when(planService.getPlan(99L)).thenThrow(new PlanNotFoundException(99L));

        mockMvc.perform(get("/api/v1/plans/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/v1/plans/99"));
    }

    @Test
    void getRejectsInvalidId() throws Exception {
        mockMvc.perform(get("/api/v1/plans/0"))
                .andExpect(status().isBadRequest());
    }
}
