package tn.iit.glow.planner.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.glow.planner.api.GeneratePlanRequest;
import tn.iit.glow.planner.api.PlanResponse;
import tn.iit.glow.planner.api.PlanResponse.Availability;
import tn.iit.glow.planner.api.PlanResponse.Look;
import tn.iit.glow.planner.api.PlanResponse.LookItem;
import tn.iit.glow.planner.api.PlanResponse.Routine;
import tn.iit.glow.planner.api.PlanResponse.RoutineStep;
import tn.iit.glow.planner.api.PlanTypes.AvailabilityStatus;
import tn.iit.glow.planner.api.PlanTypes.PlanStatus;
import tn.iit.glow.planner.api.PlanTypes.ProductCategory;
import tn.iit.glow.planner.api.PlanTypes.RoutineType;
import tn.iit.glow.planner.client.CatalogClient;
import tn.iit.glow.planner.client.CatalogProduct;
import tn.iit.glow.planner.client.ProfileClient;
import tn.iit.glow.planner.client.ProfileResponse;
import tn.iit.glow.planner.client.RecommendationClient;
import tn.iit.glow.planner.client.UpstreamExceptions.NoCandidateProducts;
import tn.iit.glow.planner.client.UpstreamExceptions.Timeout;
import tn.iit.glow.planner.client.UpstreamExceptions.Unavailable;
import tn.iit.glow.planner.client.partner.PartnerAvailability;
import tn.iit.glow.planner.client.partner.PartnerStoreClient;
import tn.iit.glow.planner.persistence.GeneratedPlan;
import tn.iit.glow.planner.persistence.GeneratedPlanRepository;
import tn.iit.glow.planner.persistence.PlanNotFoundException;
import tn.iit.glow.recommendation.grpc.Recommendation;

@Service
public class PlannerService {
    private final ProfileClient profileClient;
    private final CatalogClient catalogClient;
    private final RecommendationClient recommendationClient;
    private final PartnerStoreClient partnerStoreClient;
    private final GeneratedPlanRepository planRepository;
    private final ObjectMapper objectMapper;
    private final int maxLookItems;

    public PlannerService(
            ProfileClient profileClient,
            CatalogClient catalogClient,
            RecommendationClient recommendationClient,
            PartnerStoreClient partnerStoreClient,
            GeneratedPlanRepository planRepository,
            ObjectMapper objectMapper,
            @Value("${planner.generation.max-look-items:3}") int maxLookItems) {
        this.profileClient = profileClient;
        this.catalogClient = catalogClient;
        this.recommendationClient = recommendationClient;
        this.partnerStoreClient = partnerStoreClient;
        this.planRepository = planRepository;
        this.objectMapper = objectMapper;
        this.maxLookItems = maxLookItems;
    }

    @Transactional
    public PlanResponse generate(GeneratePlanRequest request) {
        ProfileResponse profile = profileClient.getProfile(request.profileId());
        List<String> colors = resolveColors(request.preferredColors(), profile.favoriteColors());
        String style = request.style() == null || request.style().isBlank()
                ? profile.stylePreference()
                : request.style().trim();

        List<CatalogProduct> products = catalogClient.findCandidates(request.categories(), request.budget());
        Map<Long, CatalogProduct> productsById = new HashMap<>();
        for (CatalogProduct product : products) {
            if (product.id() != null && product.price() != null && product.category() != null) {
                productsById.put(product.id(), product);
            }
        }
        if (productsById.isEmpty()) {
            throw new NoCandidateProducts();
        }

        List<String> warnings = new ArrayList<>();
        PlanStatus status = PlanStatus.COMPLETE;
        List<Recommendation> recommendations;
        try {
            recommendations = recommendationClient.rank(style, colors, request.occasion(), request.budget());
        } catch (Unavailable | Timeout exception) {
            recommendations = List.of();
            warnings.add("Recommendation service unavailable; catalog ordering was used");
            status = PlanStatus.PARTIAL;
        }

        if (recommendations.isEmpty() && status == PlanStatus.COMPLETE) {
            warnings.add("Recommendation returned no products; catalog ordering was used");
            status = PlanStatus.PARTIAL;
        }

        List<Candidate> candidates = orderCandidates(productsById, recommendations);
        if (candidates.isEmpty()) {
            candidates = catalogFallback(productsById.values());
            if (!recommendations.isEmpty()) {
                warnings.add("Recommendation results did not match catalog products; catalog ordering was used");
                status = PlanStatus.PARTIAL;
            }
        }

        List<Candidate> selected = selectLookItems(candidates, request.budget());
        if (selected.isEmpty()) {
            throw new NoCandidateProducts();
        }

        List<LookItem> items = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (Candidate candidate : selected) {
            PartnerAvailability result = partnerStoreClient.checkAvailability(candidate.product().id());
            Availability availability = result.availability();
            if (availability.status() != AvailabilityStatus.AVAILABLE) {
                status = PlanStatus.PARTIAL;
            }
            if (result.warning() != null) {
                warnings.add(result.warning());
            }
            CatalogProduct product = candidate.product();
            items.add(new LookItem(
                    product.id(),
                    product.name(),
                    category(product.category()),
                    product.brand(),
                    product.price(),
                    product.imageUrl(),
                    candidate.rank(),
                    candidate.score(),
                    candidate.alternative(),
                    candidate.replacesProductId(),
                    availability));
            totalPrice = totalPrice.add(product.price());
        }

        List<Routine> routines = buildRoutines(request, items);
        Look look = new Look(
                null,
                buildTitle(request, style),
                "Personalized for " + profile.fullName(),
                totalPrice,
                totalPrice.compareTo(request.budget()) <= 0,
                items);
        PlanResponse draft = new PlanResponse(
                null,
                request.profileId(),
                request.occasion(),
                request.budget(),
                status,
                Instant.now(),
                List.of(look),
                routines,
                warnings.stream().distinct().toList());
        GeneratedPlan saved = planRepository.save(new GeneratedPlan("{}"));
        PlanResponse response = draft.withId(saved.getId());
        saved.setResponseJson(writeJson(response));
        planRepository.save(saved);
        return response;
    }

    @Transactional(readOnly = true)
    public PlanResponse getById(Long id) {
        GeneratedPlan stored = planRepository.findById(id).orElseThrow(() -> new PlanNotFoundException(id));
        try {
            return objectMapper.readValue(stored.getResponseJson(), PlanResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored plan " + id + " contains invalid JSON", exception);
        }
    }

    private List<Candidate> orderCandidates(
            Map<Long, CatalogProduct> productsById, List<Recommendation> recommendations) {
        List<Candidate> candidates = new ArrayList<>();
        Set<Long> included = new HashSet<>();
        for (Recommendation recommendation : recommendations) {
            long productId;
            try {
                productId = Long.parseLong(recommendation.getProductId());
            } catch (NumberFormatException exception) {
                continue;
            }
            CatalogProduct product = productsById.get(productId);
            if (product == null || !included.add(productId)) {
                continue;
            }
            candidates.add(new Candidate(
                    product,
                    recommendation.getRank() > 0 ? recommendation.getRank() : candidates.size() + 1,
                    recommendation.getScore(),
                    recommendation.getIsAlternative(),
                    null));
        }
        return candidates;
    }

    private List<Candidate> catalogFallback(Iterable<CatalogProduct> products) {
        List<CatalogProduct> sorted = new ArrayList<>();
        products.forEach(sorted::add);
        sorted.sort(Comparator.comparing(CatalogProduct::price).thenComparing(CatalogProduct::name));
        List<Candidate> candidates = new ArrayList<>();
        for (CatalogProduct product : sorted) {
            candidates.add(new Candidate(product, candidates.size() + 1, null, false, null));
        }
        return candidates;
    }

    private List<Candidate> selectLookItems(List<Candidate> candidates, BigDecimal budget) {
        List<Candidate> ordered = candidates.stream()
                .sorted(Comparator.comparing(Candidate::alternative).thenComparingInt(Candidate::rank))
                .toList();
        List<Candidate> selected = new ArrayList<>();
        Set<ProductCategory> categories = EnumSet.noneOf(ProductCategory.class);
        BigDecimal total = BigDecimal.ZERO;
        for (Candidate candidate : ordered) {
            ProductCategory category = category(candidate.product().category());
            if (category == null || categories.contains(category)
                    || total.add(candidate.product().price()).compareTo(budget) > 0) {
                continue;
            }
            selected.add(candidate);
            categories.add(category);
            total = total.add(candidate.product().price());
            if (selected.size() >= maxLookItems) {
                break;
            }
        }
        return selected;
    }

    private List<Routine> buildRoutines(GeneratePlanRequest request, List<LookItem> items) {
        if (Boolean.FALSE.equals(request.includeRoutine())) {
            return List.of();
        }
        List<RoutineType> types = request.routineTypes() == null || request.routineTypes().isEmpty()
                ? List.of(RoutineType.SKINCARE, RoutineType.MAKEUP)
                : request.routineTypes().stream().distinct().toList();
        List<Routine> routines = new ArrayList<>();
        for (RoutineType type : types) {
            ProductCategory category = type == RoutineType.MAKEUP
                    ? ProductCategory.MAKEUP
                    : ProductCategory.SKINCARE;
            LookItem product = items.stream().filter(item -> item.category() == category).findFirst().orElse(null);
            String productName = product == null ? null : product.name();
            Long productId = product == null ? null : product.productId();
            List<String> actions = type == RoutineType.MAKEUP
                    ? List.of("Prepare the skin", "Apply makeup", "Finish the look")
                    : List.of("Cleanse the skin", "Apply treatment", "Moisturize", "Apply sun protection");
            List<RoutineStep> steps = new ArrayList<>();
            for (int index = 0; index < actions.size(); index++) {
                steps.add(new RoutineStep(index + 1, actions.get(index), productId, productName));
            }
            routines.add(new Routine((long) routines.size() + 1, type,
                    type == RoutineType.MAKEUP ? "Makeup routine" : "Skincare routine", steps));
        }
        return routines;
    }

    private List<String> resolveColors(List<String> overrides, String profileColors) {
        if (overrides != null) {
            return overrides.stream().filter(color -> color != null && !color.isBlank())
                    .map(String::trim).toList();
        }
        if (profileColors == null || profileColors.isBlank()) {
            return List.of();
        }
        return List.of(profileColors.split("\\s*[,;]\\s*")).stream()
                .filter(color -> !color.isBlank()).toList();
    }

    private ProductCategory category(String value) {
        if (value == null) {
            return null;
        }
        try {
            return ProductCategory.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String buildTitle(GeneratePlanRequest request, String style) {
        String occasion = request.occasion().name().toLowerCase(Locale.ROOT);
        return style == null || style.isBlank()
                ? "Look for " + occasion
                : "Look " + occasion + " " + style.trim();
    }

    private String writeJson(PlanResponse response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Generated plan could not be serialized", exception);
        }
    }

    private record Candidate(
            CatalogProduct product, int rank, Double score, boolean alternative, Long replacesProductId) {}
}
