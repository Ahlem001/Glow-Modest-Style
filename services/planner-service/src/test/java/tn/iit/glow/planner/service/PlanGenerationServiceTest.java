package tn.iit.glow.planner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.glow.planner.client.grpc.RecommendationClient;
import tn.iit.glow.planner.client.rest.CatalogClient;
import tn.iit.glow.planner.client.rest.CatalogProductDto;
import tn.iit.glow.planner.client.rest.ProfileClient;
import tn.iit.glow.planner.client.rest.ProfileDto;
import tn.iit.glow.planner.client.soap.PartnerStoreClient;
import tn.iit.glow.planner.config.PlannerProperties;
import tn.iit.glow.planner.dto.GenerateLookRequest;
import tn.iit.glow.planner.dto.LookItemDto;
import tn.iit.glow.planner.dto.PlanResponse;
import tn.iit.glow.planner.entity.Plan;
import tn.iit.glow.planner.exception.NoCandidateProductsException;
import tn.iit.glow.planner.exception.PlanNotFoundException;
import tn.iit.glow.planner.exception.ProfileNotFoundException;
import tn.iit.glow.planner.exception.UpstreamUnavailableException;
import tn.iit.glow.planner.model.AvailabilityStatus;
import tn.iit.glow.planner.model.Candidate;
import tn.iit.glow.planner.model.Occasion;
import tn.iit.glow.planner.model.PlanStatus;
import tn.iit.glow.planner.model.ProductCategory;
import tn.iit.glow.planner.model.SearchCriteria;
import tn.iit.glow.planner.model.StockCheck;
import tn.iit.glow.planner.repository.PlanRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlanGenerationServiceTest {

    private ProfileClient profileClient;
    private CatalogClient catalogClient;
    private RecommendationClient recommendationClient;
    private PartnerStoreClient partnerStoreClient;
    private PlanRepository planRepository;
    private PlanGenerationService service;

    @BeforeEach
    void setUp() {
        profileClient = mock(ProfileClient.class);
        catalogClient = mock(CatalogClient.class);
        recommendationClient = mock(RecommendationClient.class);
        partnerStoreClient = mock(PartnerStoreClient.class);
        planRepository = mock(PlanRepository.class);
        PlannerProperties properties = new PlannerProperties(null, new PlannerProperties.Generation(2, 2));
        service = new PlanGenerationService(profileClient, catalogClient, recommendationClient,
                partnerStoreClient, planRepository, new ObjectMapper().findAndRegisterModules(), properties);

        when(profileClient.getProfile(1L))
                .thenReturn(new ProfileDto(1L, "Amal", "elegant", "beige, noir", new BigDecimal("300")));
        when(catalogClient.findCandidates(any())).thenReturn(List.of(
                new CatalogProductDto(10L, "Abaya lin", "clothing", "Modest Line", new BigDecimal("90"), "img10"),
                new CatalogProductDto(11L, "Hijab coton", "hijab", "Modest Line", new BigDecimal("20"), "img11")));
        when(planRepository.save(any(Plan.class))).thenAnswer(inv -> {
            Plan plan = inv.getArgument(0);
            ReflectionTestUtils.setField(plan, "id", 42L);
            return plan;
        });
        when(partnerStoreClient.checkAvailability(anyString())).thenReturn(StockCheck.available(5));
    }

    private static GenerateLookRequest request(String budget) {
        return new GenerateLookRequest(1L, Occasion.WEDDING, new BigDecimal(budget),
                null, null, null, true, null);
    }

    private static List<Candidate> ranked() {
        return List.of(
                new Candidate("P2", "Hijab satin noir", ProductCategory.HIJAB, null, new BigDecimal("45"), null, 1, 0.9, false),
                new Candidate("P4", "Robe longue bordeaux", ProductCategory.CLOTHING, null, new BigDecimal("120"), null, 2, 0.8, false),
                new Candidate("P6", "Palette makeup nude", ProductCategory.MAKEUP, null, new BigDecimal("35"), null, 3, 0.7, false),
                new Candidate("P5", "Serum hydratant", ProductCategory.SKINCARE, null, new BigDecimal("30"), null, 4, 0.6, false),
                new Candidate("P1", "Hijab jersey beige", ProductCategory.HIJAB, null, new BigDecimal("25"), null, 5, 0.5, true));
    }

    @Test
    void generatesCompletePlanAndSavesIt() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt())).thenReturn(ranked());

        PlanResponse plan = service.generate(request("300"));

        assertThat(plan.id()).isEqualTo(42L);
        assertThat(plan.status()).isEqualTo(PlanStatus.COMPLETE);
        assertThat(plan.looks()).isNotEmpty();
        assertThat(plan.looks().get(0).items()).extracting(LookItemDto::productId).contains("P4", "P2", "P6", "P5");
        assertThat(plan.looks().get(0).withinBudget()).isTrue();
        assertThat(plan.routines()).hasSize(2);
        assertThat(plan.warnings()).isEmpty();
        verify(planRepository).save(any(Plan.class));
    }

    @Test
    void sendsProfilePreferencesAndOccasionToRecommendation() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt())).thenReturn(ranked());
        ArgumentCaptor<SearchCriteria> captor = ArgumentCaptor.forClass(SearchCriteria.class);

        service.generate(request("300"));

        verify(recommendationClient).rank(captor.capture(), anyInt());
        SearchCriteria criteria = captor.getValue();
        assertThat(criteria.style()).isEqualTo("elegant");
        assertThat(criteria.colors()).containsExactly("beige", "noir");
        assertThat(criteria.occasion()).isEqualTo("mariage");
        assertThat(criteria.maxBudget()).isEqualByComparingTo("300");
    }

    @Test
    void replacesOutOfStockProductWithAlternative() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt())).thenReturn(ranked());
        when(partnerStoreClient.checkAvailability("P2")).thenReturn(StockCheck.outOfStock(0));

        PlanResponse plan = service.generate(request("300"));

        LookItemDto hijab = plan.looks().get(0).items().stream()
                .filter(i -> i.category() == ProductCategory.HIJAB).findFirst().orElseThrow();
        assertThat(hijab.productId()).isEqualTo("P1");
        assertThat(hijab.alternative()).isTrue();
        assertThat(hijab.replacesProductId()).isEqualTo("P2");
        assertThat(hijab.availability().status()).isEqualTo(AvailabilityStatus.AVAILABLE);
    }

    @Test
    void fallsBackToCatalogWhenRecommendationIsDown() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt()))
                .thenThrow(new UpstreamUnavailableException("RECOMMENDATION_UNAVAILABLE", "down"));

        PlanResponse plan = service.generate(request("300"));

        assertThat(plan.status()).isEqualTo(PlanStatus.PARTIAL);
        assertThat(plan.warnings()).contains(PlanGenerationService.WARN_RECOMMENDATION_DOWN);
        assertThat(plan.looks().get(0).items()).extracting(LookItemDto::productId).contains("10", "11");
    }

    @Test
    void marksStockUnknownWhenPartnerStoreIsDown() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt())).thenReturn(ranked());
        when(partnerStoreClient.checkAvailability(anyString())).thenReturn(StockCheck.partnerDown());

        PlanResponse plan = service.generate(request("300"));

        assertThat(plan.status()).isEqualTo(PlanStatus.PARTIAL);
        assertThat(plan.warnings()).contains(PlanGenerationService.WARN_PARTNER_DOWN);
        assertThat(plan.looks().get(0).items())
                .allMatch(i -> i.availability().status() == AvailabilityStatus.UNKNOWN);
    }

    @Test
    void failsWhenNothingFitsTheBudget() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt())).thenReturn(ranked());

        assertThatThrownBy(() -> service.generate(request("5")))
                .isInstanceOf(NoCandidateProductsException.class);
        verify(planRepository, never()).save(any());
    }

    @Test
    void propagatesUnknownProfile() {
        when(profileClient.getProfile(99L)).thenThrow(new ProfileNotFoundException(99L));
        GenerateLookRequest request = new GenerateLookRequest(99L, Occasion.DAILY, new BigDecimal("100"),
                null, null, null, false, null);

        assertThatThrownBy(() -> service.generate(request)).isInstanceOf(ProfileNotFoundException.class);
    }

    @Test
    void readsBackASavedPlan() {
        when(recommendationClient.rank(any(SearchCriteria.class), anyInt())).thenReturn(ranked());
        ArgumentCaptor<Plan> saved = ArgumentCaptor.forClass(Plan.class);
        PlanResponse generated = service.generate(request("300"));
        verify(planRepository).save(saved.capture());
        when(planRepository.findById(42L)).thenReturn(Optional.of(saved.getValue()));

        PlanResponse read = service.getPlan(42L);

        assertThat(read.looks().get(0).items()).extracting(LookItemDto::productId)
                .containsExactlyElementsOf(generated.looks().get(0).items().stream().map(LookItemDto::productId).toList());
        assertThat(read.looks().get(0).totalPrice()).isEqualByComparingTo(generated.looks().get(0).totalPrice());
        assertThat(read.routines()).isEqualTo(generated.routines());
    }

    @Test
    void unknownPlanIsNotFound() {
        when(planRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPlan(7L)).isInstanceOf(PlanNotFoundException.class);
    }
}
