package tn.iit.glow.recommendation.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.iit.glow.recommendation.grpc.Criteria;
import tn.iit.glow.recommendation.grpc.Recommendation;
import tn.iit.glow.recommendation.model.ScoredProduct;

/** Construit la liste finale : recommandations principales puis alternatives. */
@Service
public class RecommendationEngine {

    public static final int DEFAULT_LIMIT = 5;
    public static final int MAX_ALTERNATIVES = 3;

    private final ProductSource source;
    private final ScoringService scoring;

    public RecommendationEngine(ProductSource source, ScoringService scoring) {
        this.source = source;
        this.scoring = scoring;
    }

    public List<Recommendation> recommend(Criteria c, int limit) {
        int max = limit > 0 ? limit : DEFAULT_LIMIT;
        List<ScoredProduct> scored = scoring.scoreAll(
                source.findAll(), c.getStyle(), c.getColorsList(), c.getOccasion(), c.getMaxBudget());

        List<Recommendation> out = new ArrayList<>();
        List<ScoredProduct> rest = new ArrayList<>();
        int rank = 1;
        for (ScoredProduct sp : scored) {
            if (scoring.inBudget(sp.product(), c.getMaxBudget()) && rank <= max) {
                out.add(toProto(sp, rank++, false));
            } else {
                rest.add(sp);
            }
        }
        // Alternatives : meilleurs produits restants, sans doublon avec les principaux
        int alt = 0;
        for (ScoredProduct sp : rest) {
            if (alt >= MAX_ALTERNATIVES) break;
            out.add(toProto(sp, rank++, true));
            alt++;
        }
        return out;
    }

    public boolean hasProducts() {
        return !source.findAll().isEmpty();
    }

    private Recommendation toProto(ScoredProduct sp, int rank, boolean alternative) {
        return Recommendation.newBuilder()
                .setProductId(sp.product().id())
                .setName(sp.product().name())
                .setCategory(sp.product().category())
                .setPrice(sp.product().price())
                .setScore(sp.score())
                .setRank(rank)
                .setIsAlternative(alternative)
                .setReason(sp.reason())
                .build();
    }
}
