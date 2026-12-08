package tn.iit.glow.planner.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.planner.api.PlanTypes.PlanStatus;
import tn.iit.glow.planner.service.PlannerService;

@WebMvcTest(PlannerController.class)
class PlannerControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PlannerService plannerService;

    @Test
    void generateReturnsCreatedPlanAndLocation() throws Exception {
        PlanResponse plan = new PlanResponse(
                42L, 1L, Occasion.WEDDING, new BigDecimal("150.00"), PlanStatus.COMPLETE,
                Instant.parse("2026-11-26T10:00:00Z"), List.of(), List.of(), List.of());
        when(plannerService.generate(any(GeneratePlanRequest.class))).thenReturn(plan);
        GeneratePlanRequest request = new GeneratePlanRequest(
                1L, Occasion.WEDDING, new BigDecimal("150.00"),
                null, null, null, true, null);

        mockMvc.perform(post("/api/v1/plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/plans/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.status").value("COMPLETE"));

        verify(plannerService).generate(any(GeneratePlanRequest.class));
    }

    @Test
    void generateRejectsNonPositiveBudget() throws Exception {
        GeneratePlanRequest request = new GeneratePlanRequest(
                1L, Occasion.WEDDING, BigDecimal.ZERO,
                null, null, null, true, null);

        mockMvc.perform(post("/api/v1/plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details[0].field").value("budget"));
    }
}
