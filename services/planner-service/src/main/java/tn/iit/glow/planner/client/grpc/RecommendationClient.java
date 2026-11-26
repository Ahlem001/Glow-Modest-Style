package tn.iit.glow.planner.client.grpc;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tn.iit.glow.planner.exception.NoRankedProductsException;
import tn.iit.glow.planner.exception.PlannerException;
import tn.iit.glow.planner.exception.UpstreamTimeoutException;
import tn.iit.glow.planner.exception.UpstreamUnavailableException;
import tn.iit.glow.planner.model.Candidate;
import tn.iit.glow.planner.model.ProductCategory;
import tn.iit.glow.planner.model.SearchCriteria;
import tn.iit.glow.recommendation.grpc.Criteria;
import tn.iit.glow.recommendation.grpc.RankRequest;
import tn.iit.glow.recommendation.grpc.Recommendation;
import tn.iit.glow.recommendation.grpc.RecommendationServiceGrpc;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Client gRPC vers le Recommendation Service (Molka), contrat recommendation/v1.
 * - RankProducts (unaire) par defaut
 * - StreamRecommendations (server-streaming) si planner.clients.recommendation.use-streaming=true
 * Une deadline explicite est appliquee a chaque appel.
 */
public class RecommendationClient {

    private static final Logger log = LoggerFactory.getLogger(RecommendationClient.class);
    private static final String SERVICE = "Recommendation Service";

    private final RecommendationServiceGrpc.RecommendationServiceBlockingStub stub;
    private final Duration deadline;
    private final boolean useStreaming;

    public RecommendationClient(ManagedChannel channel, Duration deadline, boolean useStreaming) {
        this.stub = RecommendationServiceGrpc.newBlockingStub(channel);
        this.deadline = deadline;
        this.useStreaming = useStreaming;
    }

    @CircuitBreaker(name = "recommendationService", fallbackMethod = "rankFallback")
    public List<Candidate> rank(SearchCriteria criteria, int limit) {
        RankRequest request = toRequest(criteria, limit);
        RecommendationServiceGrpc.RecommendationServiceBlockingStub callStub =
                stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS);
        try {
            List<Recommendation> recommendations;
            if (useStreaming) {
                recommendations = new ArrayList<>();
                Iterator<Recommendation> stream = callStub.streamRecommendations(request);
                while (stream.hasNext()) {
                    recommendations.add(stream.next());
                }
            } else {
                recommendations = callStub.rankProducts(request).getRecommendationsList();
            }
            log.debug("{} a renvoye {} recommandations (streaming={})", SERVICE, recommendations.size(), useStreaming);
            return recommendations.stream()
                    .map(RecommendationClient::toCandidate)
                    .flatMap(Optional::stream)
                    .toList();
        } catch (StatusRuntimeException e) {
            throw toPlannerException(e);
        }
    }

    private List<Candidate> rankFallback(SearchCriteria criteria, int limit, Throwable error) {
        if (error instanceof PlannerException plannerException) {
            throw plannerException;
        }
        log.warn("{} indisponible (circuit breaker) : {}", SERVICE, error.toString());
        throw new UpstreamUnavailableException("RECOMMENDATION_UNAVAILABLE", SERVICE + " est temporairement indisponible");
    }

    static RankRequest toRequest(SearchCriteria criteria, int limit) {
        Criteria.Builder c = Criteria.newBuilder()
                .setStyle(nullToEmpty(criteria.style()))
                .setOccasion(nullToEmpty(criteria.occasion()))
                .setMaxBudget(criteria.maxBudget() == null ? 0 : criteria.maxBudget().doubleValue());
        if (criteria.colors() != null) {
            c.addAllColors(criteria.colors());
        }
        return RankRequest.newBuilder().setCriteria(c).setLimit(limit).build();
    }

    static Optional<Candidate> toCandidate(Recommendation r) {
        return ProductCategory.from(r.getCategory()).map(category -> new Candidate(
                r.getProductId(),
                r.getName(),
                category,
                null,
                BigDecimal.valueOf(r.getPrice()),
                null,
                r.getRank(),
                r.getScore(),
                r.getIsAlternative()));
    }

    /** Statuts gRPC -> erreurs metier (voir le contrat recommendation.proto). */
    static PlannerException toPlannerException(StatusRuntimeException e) {
        return switch (e.getStatus().getCode()) {
            case NOT_FOUND -> new NoRankedProductsException();
            case DEADLINE_EXCEEDED -> new UpstreamTimeoutException(SERVICE);
            default -> new UpstreamUnavailableException("RECOMMENDATION_UNAVAILABLE",
                    SERVICE + " a repondu " + e.getStatus().getCode() + " : " + e.getStatus().getDescription());
        };
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
