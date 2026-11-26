package tn.iit.glow.planner.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.glow.planner.client.grpc.RecommendationClient;
import tn.iit.glow.planner.client.rest.CatalogClient;
import tn.iit.glow.planner.client.rest.CatalogProductDto;
import tn.iit.glow.planner.client.rest.ProfileClient;
import tn.iit.glow.planner.client.rest.ProfileDto;
import tn.iit.glow.planner.client.soap.PartnerStoreClient;
import tn.iit.glow.planner.config.PlannerProperties;
import tn.iit.glow.planner.dto.AvailabilityDto;
import tn.iit.glow.planner.dto.GenerateLookRequest;
import tn.iit.glow.planner.dto.LookDto;
import tn.iit.glow.planner.dto.LookItemDto;
import tn.iit.glow.planner.dto.PlanContent;
import tn.iit.glow.planner.dto.PlanResponse;
import tn.iit.glow.planner.dto.RoutineDto;
import tn.iit.glow.planner.dto.RoutineStepDto;
import tn.iit.glow.planner.entity.Plan;
import tn.iit.glow.planner.exception.NoCandidateProductsException;
import tn.iit.glow.planner.exception.NoRankedProductsException;
import tn.iit.glow.planner.exception.PlanNotFoundException;
import tn.iit.glow.planner.exception.UpstreamTimeoutException;
import tn.iit.glow.planner.exception.UpstreamUnavailableException;
import tn.iit.glow.planner.model.AvailabilityStatus;
import tn.iit.glow.planner.model.Candidate;
import tn.iit.glow.planner.model.PlanStatus;
import tn.iit.glow.planner.model.ProductCategory;
import tn.iit.glow.planner.model.RoutineType;
import tn.iit.glow.planner.model.SearchCriteria;
import tn.iit.glow.planner.model.StockCheck;
import tn.iit.glow.planner.repository.PlanRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestration de la generation d'un look et d'une routine :
 * 1. Profile Service (REST)        -> preferences de l'utilisatrice   [critique]
 * 2. Catalog Service (REST)        -> produits candidats dans le budget [critique]
 * 3. Recommendation Service (gRPC) -> classement + alternatives        [non critique : fallback catalogue]
 * 4. Partner Store (SOAP)          -> disponibilite du stock          [non critique : statut UNKNOWN]
 * 5. Sauvegarde du resultat dans planner_db
 */
@Service
public class PlanGenerationService {

    private static final Logger log = LoggerFactory.getLogger(PlanGenerationService.class);

    /** Ordre des pieces dans un look. */
    private static final List<ProductCategory> LOOK_ORDER = List.of(
            ProductCategory.CLOTHING, ProductCategory.HIJAB, ProductCategory.MAKEUP, ProductCategory.SKINCARE);

    static final String WARN_RECOMMENDATION_DOWN =
            "Recommendation Service indisponible - classement simplifie du catalogue applique";
    static final String WARN_PARTNER_DOWN =
            "Stock partenaire indisponible - statut UNKNOWN applique";
    static final String WARN_UNKNOWN_PRODUCTS =
            "Certains produits ne sont pas references chez le partenaire - statut UNKNOWN";

    private final ProfileClient profileClient;
    private final CatalogClient catalogClient;
    private final RecommendationClient recommendationClient;
    private final PartnerStoreClient partnerStoreClient;
    private final PlanRepository planRepository;
    private final ObjectMapper objectMapper;
    private final int maxLooks;
    private final int maxAlternatives;

    public PlanGenerationService(ProfileClient profileClient,
                                 CatalogClient catalogClient,
                                 RecommendationClient recommendationClient,
                                 PartnerStoreClient partnerStoreClient,
                                 PlanRepository planRepository,
                                 ObjectMapper objectMapper,
                                 PlannerProperties properties) {
        this.profileClient = profileClient;
        this.catalogClient = catalogClient;
        this.recommendationClient = recommendationClient;
        this.partnerStoreClient = partnerStoreClient;
        this.planRepository = planRepository;
        this.objectMapper = objectMapper;
        this.maxLooks = Math.max(1, properties.generation().maxLooks());
        this.maxAlternatives = Math.max(0, properties.generation().maxAlternatives());
    }

    // =====================================================================
    //  POST /api/v1/plans/generate
    // =====================================================================

    /** Pas de @Transactional ici : on n'ouvre pas de transaction pendant les appels reseau. */
    public PlanResponse generate(GenerateLookRequest request) {
        List<String> warnings = new ArrayList<>();
        boolean partial = false;

        // 1. Profil (REST) : les valeurs de la requete remplacent celles du profil
        ProfileDto profile = profileClient.getProfile(request.profileId());
        String style = hasText(request.style()) ? request.style() : profile.stylePreference();
        List<String> colors = (request.preferredColors() != null && !request.preferredColors().isEmpty())
                ? request.preferredColors()
                : splitColors(profile.favoriteColors());
        BigDecimal budget = request.budget();
        Set<ProductCategory> categories = (request.categories() == null || request.categories().isEmpty())
                ? EnumSet.allOf(ProductCategory.class)
                : EnumSet.copyOf(request.categories());

        // 2. Produits candidats (REST)
        List<CatalogProductDto> catalogProducts = catalogClient.findCandidates(budget);
        Map<String, CatalogProductDto> catalogById = catalogProducts.stream()
                .filter(p -> p.id() != null)
                .collect(Collectors.toMap(p -> String.valueOf(p.id()), Function.identity(), (a, b) -> a));

        // 3. Classement (gRPC) avec fallback sur le catalogue
        SearchCriteria criteria = new SearchCriteria(style, colors, request.occasion().recommendationValue(), budget);
        List<Candidate> ranked;
        try {
            ranked = recommendationClient.rank(criteria, maxLooks * LOOK_ORDER.size()).stream()
                    .map(c -> enrich(c, catalogById))
                    .toList();
        } catch (NoRankedProductsException e) {
            log.info("Recommendation : aucun produit classe, utilisation du catalogue");
            ranked = fallbackRanking(catalogProducts);
        } catch (UpstreamUnavailableException | UpstreamTimeoutException e) {
            log.warn("Recommendation indisponible ({}), fallback catalogue", e.getMessage());
            partial = true;
            warnings.add(WARN_RECOMMENDATION_DOWN);
            ranked = fallbackRanking(catalogProducts);
        }

        List<Candidate> candidates = ranked.stream()
                .filter(c -> categories.contains(c.category()))
                .filter(c -> c.price() != null && c.price().compareTo(budget) <= 0)
                .toList();
        if (candidates.isEmpty()) {
            throw new NoCandidateProductsException();
        }

        // 4. Looks + verification du stock (SOAP)
        StockTracker stock = new StockTracker();
        List<LookDto> looks = buildLooks(candidates, budget, request, stock);
        if (looks.isEmpty()) {
            throw new NoCandidateProductsException();
        }
        if (stock.partnerDown) {
            partial = true;
            warnings.add(WARN_PARTNER_DOWN);
        } else if (stock.unknownProduct) {
            warnings.add(WARN_UNKNOWN_PRODUCTS);
        }

        // 5. Routines
        boolean includeRoutine = request.includeRoutine() == null || request.includeRoutine();
        List<RoutineDto> routines = includeRoutine
                ? buildRoutines(candidates, request.routineTypes())
                : List.of();

        // 6. Sauvegarde dans planner_db
        PlanStatus status = partial ? PlanStatus.PARTIAL : PlanStatus.COMPLETE;
        PlanContent content = new PlanContent(looks, routines, warnings);
        Plan saved = planRepository.save(
                new Plan(request.profileId(), request.occasion(), budget, status, toJson(content)));
        log.info("Plan {} genere pour le profil {} : {} look(s), statut {}",
                saved.getId(), request.profileId(), looks.size(), status);
        return toResponse(saved, content);
    }

    // =====================================================================
    //  GET /api/v1/plans/{id}
    // =====================================================================

    @Transactional(readOnly = true)
    public PlanResponse getPlan(Long id) {
        Plan plan = planRepository.findById(id).orElseThrow(() -> new PlanNotFoundException(id));
        return toResponse(plan, fromJson(plan.getResultJson()));
    }

    // =====================================================================
    //  Construction des looks
    // =====================================================================

    private List<LookDto> buildLooks(List<Candidate> candidates, BigDecimal budget,
                                     GenerateLookRequest request, StockTracker stock) {
        Map<ProductCategory, List<Candidate>> mainByCategory = new LinkedHashMap<>();
        Map<ProductCategory, List<Candidate>> alternativesByCategory = new LinkedHashMap<>();
        candidates.stream()
                .sorted(Comparator.comparingInt(Candidate::rank))
                .forEach(c -> (c.alternative() ? alternativesByCategory : mainByCategory)
                        .computeIfAbsent(c.category(), k -> new ArrayList<>())
                        .add(c));

        Set<String> used = new HashSet<>();
        List<LookDto> looks = new ArrayList<>();

        for (int lookIndex = 0; lookIndex < maxLooks; lookIndex++) {
            List<LookItemDto> items = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            int alternativesUsed = 0;

            for (ProductCategory category : LOOK_ORDER) {
                Candidate pick = nextUnused(mainByCategory.get(category), used, budget.subtract(total));
                if (pick == null) {
                    continue;
                }
                used.add(pick.productId());
                StockCheck check = stock.check(pick.productId());
                Candidate finalPick = pick;
                String replaces = null;

                // Produit en rupture : on cherche une alternative de la meme categorie
                if (check.status() == AvailabilityStatus.OUT_OF_STOCK && alternativesUsed < maxAlternatives) {
                    BigDecimal remaining = budget.subtract(total);
                    Optional<Candidate> replacement = findReplacement(category, alternativesByCategory,
                            mainByCategory, used, remaining, stock);
                    if (replacement.isPresent()) {
                        finalPick = replacement.get();
                        used.add(finalPick.productId());
                        check = stock.check(finalPick.productId());
                        replaces = pick.productId();
                        alternativesUsed++;
                    }
                }

                items.add(toItem(finalPick, replaces, check));
                total = total.add(finalPick.price());
            }

            if (items.isEmpty()) {
                break;
            }
            int number = looks.size() + 1;
            looks.add(new LookDto(
                    (long) number,
                    "Look " + request.occasion().label() + " #" + number,
                    describe(request),
                    total,
                    total.compareTo(budget) <= 0,
                    items));
        }
        return looks;
    }

    private Optional<Candidate> findReplacement(ProductCategory category,
                                                Map<ProductCategory, List<Candidate>> alternatives,
                                                Map<ProductCategory, List<Candidate>> mains,
                                                Set<String> used, BigDecimal remaining, StockTracker stock) {
        List<Candidate> pool = new ArrayList<>(alternatives.getOrDefault(category, List.of()));
        pool.addAll(mains.getOrDefault(category, List.of()));
        return pool.stream()
                .filter(c -> !used.contains(c.productId()))
                .filter(c -> c.price().compareTo(remaining) <= 0)
                .filter(c -> stock.check(c.productId()).status() != AvailabilityStatus.OUT_OF_STOCK)
                .findFirst()
                .map(c -> new Candidate(c.productId(), c.name(), c.category(), c.brand(), c.price(),
                        c.imageUrl(), c.rank(), c.score(), true));
    }

    private static Candidate nextUnused(List<Candidate> list, Set<String> used, BigDecimal remaining) {
        if (list == null) {
            return null;
        }
        return list.stream()
                .filter(c -> !used.contains(c.productId()))
                .filter(c -> c.price().compareTo(remaining) <= 0)
                .findFirst()
                .orElse(null);
    }

    private static LookItemDto toItem(Candidate c, String replacesProductId, StockCheck check) {
        return new LookItemDto(
                c.productId(),
                c.name(),
                c.category(),
                c.brand(),
                c.price(),
                c.imageUrl(),
                c.rank(),
                c.score(),
                c.alternative(),
                replacesProductId,
                new AvailabilityDto(check.status(), check.quantity(), Instant.now()));
    }

    private static String describe(GenerateLookRequest request) {
        return "Look propose pour l'occasion " + request.occasion().label()
                + " avec un budget de " + request.budget().stripTrailingZeros().toPlainString() + " TND";
    }

    // =====================================================================
    //  Routines
    // =====================================================================

    private List<RoutineDto> buildRoutines(List<Candidate> candidates, List<RoutineType> requestedTypes) {
        List<RoutineType> types = (requestedTypes == null || requestedTypes.isEmpty())
                ? List.of(RoutineType.SKINCARE, RoutineType.MAKEUP)
                : requestedTypes.stream().distinct().toList();

        List<RoutineDto> routines = new ArrayList<>();
        long id = 1;
        for (RoutineType type : types) {
            Candidate product = candidates.stream()
                    .filter(c -> c.category() == type.productCategory())
                    .min(Comparator.comparingInt(Candidate::rank))
                    .orElse(null);
            routines.add(type == RoutineType.SKINCARE
                    ? skincareRoutine(id++, product)
                    : makeupRoutine(id++, product));
        }
        return routines;
    }

    private static RoutineDto skincareRoutine(long id, Candidate product) {
        return new RoutineDto(id, RoutineType.SKINCARE, "Routine skincare", List.of(
                new RoutineStepDto(1, "Nettoyer le visage a l'eau tiede", null, null),
                step(2, "Appliquer le soin hydratant", product),
                new RoutineStepDto(3, "Proteger la peau (creme solaire en journee)", null, null)));
    }

    private static RoutineDto makeupRoutine(long id, Candidate product) {
        return new RoutineDto(id, RoutineType.MAKEUP, "Routine makeup", List.of(
                new RoutineStepDto(1, "Preparer la peau avec une base legere", null, null),
                step(2, "Appliquer le maquillage", product),
                new RoutineStepDto(3, "Fixer le maquillage", null, null)));
    }

    private static RoutineStepDto step(int order, String action, Candidate product) {
        return product == null
                ? new RoutineStepDto(order, action, null, null)
                : new RoutineStepDto(order, action, product.productId(), product.name());
    }

    // =====================================================================
    //  Fallback, enrichissement, conversions
    // =====================================================================

    /** Classement simplifie si Recommendation est indisponible : produits du catalogue tries par prix. */
    static List<Candidate> fallbackRanking(List<CatalogProductDto> products) {
        List<CatalogProductDto> sorted = products.stream()
                .filter(p -> p.id() != null && p.price() != null)
                .filter(p -> ProductCategory.from(p.category()).isPresent())
                .sorted(Comparator.comparing(CatalogProductDto::price))
                .toList();
        List<Candidate> result = new ArrayList<>();
        int rank = 1;
        for (CatalogProductDto p : sorted) {
            result.add(new Candidate(String.valueOf(p.id()), p.name(),
                    ProductCategory.from(p.category()).orElseThrow(), p.brand(), p.price(),
                    p.imageUrl(), rank++, null, false));
        }
        return result;
    }

    /** Complete un produit classe avec la marque et l'image du catalogue (si l'identifiant correspond). */
    private static Candidate enrich(Candidate c, Map<String, CatalogProductDto> catalogById) {
        CatalogProductDto p = catalogById.get(c.productId());
        if (p == null) {
            return c;
        }
        return new Candidate(c.productId(), c.name(), c.category(), p.brand(), c.price(), p.imageUrl(),
                c.rank(), c.score(), c.alternative());
    }

    private static List<String> splitColors(String colors) {
        if (!hasText(colors)) {
            return List.of();
        }
        return Arrays.stream(colors.split("[,;]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private PlanResponse toResponse(Plan plan, PlanContent content) {
        return new PlanResponse(plan.getId(), plan.getProfileId(), plan.getOccasion(), plan.getBudget(),
                plan.getStatus(), plan.getCreatedAt(), content.looks(), content.routines(), content.warnings());
    }

    private String toJson(PlanContent content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Impossible de serialiser le plan", e);
        }
    }

    private PlanContent fromJson(String json) {
        try {
            return objectMapper.readValue(json, PlanContent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Plan illisible en base", e);
        }
    }

    /** Memorise les verifications de stock : un seul appel SOAP par produit et par generation. */
    private final class StockTracker {
        private final Map<String, StockCheck> cache = new LinkedHashMap<>();
        private boolean partnerDown;
        private boolean unknownProduct;

        StockCheck check(String productId) {
            return cache.computeIfAbsent(productId, id -> {
                StockCheck result = partnerStoreClient.checkAvailability(id);
                if (result.partnerUnavailable()) {
                    partnerDown = true;
                } else if (result.status() == AvailabilityStatus.UNKNOWN) {
                    unknownProduct = true;
                }
                return result;
            });
        }
    }
}
