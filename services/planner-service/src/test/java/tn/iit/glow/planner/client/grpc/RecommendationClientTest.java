package tn.iit.glow.planner.client.grpc;

import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.iit.glow.planner.exception.NoRankedProductsException;
import tn.iit.glow.planner.exception.UpstreamUnavailableException;
import tn.iit.glow.planner.model.Candidate;
import tn.iit.glow.planner.model.ProductCategory;
import tn.iit.glow.planner.model.SearchCriteria;
import tn.iit.glow.recommendation.grpc.RankRequest;
import tn.iit.glow.recommendation.grpc.RankResponse;
import tn.iit.glow.recommendation.grpc.Recommendation;
import tn.iit.glow.recommendation.grpc.RecommendationServiceGrpc;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Teste le vrai client gRPC contre un serveur gRPC en memoire qui respecte le contrat recommendation/v1. */
class RecommendationClientTest {

    private static final List<Recommendation> RECOMMENDATIONS = List.of(
            Recommendation.newBuilder().setProductId("P2").setName("Hijab satin noir").setCategory("hijab")
                    .setPrice(45).setScore(0.9).setRank(1).build(),
            Recommendation.newBuilder().setProductId("P1").setName("Hijab jersey beige").setCategory("hijab")
                    .setPrice(25).setScore(0.4).setRank(2).setIsAlternative(true).build());

    private Server server;
    private ManagedChannel channel;
    private final FakeRecommendationService fake = new FakeRecommendationService();

    @BeforeEach
    void start() throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor().addService(fake).build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
    }

    @AfterEach
    void stop() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    private static SearchCriteria criteria() {
        return new SearchCriteria("elegant", List.of("noir"), "mariage", new BigDecimal("150"));
    }

    @Test
    void unaryCallMapsRecommendations() {
        RecommendationClient client = new RecommendationClient(channel, Duration.ofSeconds(2), false);

        List<Candidate> result = client.rank(criteria(), 5);

        assertThat(result).extracting(Candidate::productId).containsExactly("P2", "P1");
        assertThat(result.get(0).category()).isEqualTo(ProductCategory.HIJAB);
        assertThat(result.get(1).alternative()).isTrue();
        assertThat(fake.lastRequest.getCriteria().getOccasion()).isEqualTo("mariage");
        assertThat(fake.lastRequest.getCriteria().getMaxBudget()).isEqualTo(150.0);
        assertThat(fake.lastRequest.getLimit()).isEqualTo(5);
    }

    @Test
    void streamingCallCollectsAllRecommendations() {
        RecommendationClient client = new RecommendationClient(channel, Duration.ofSeconds(2), true);

        List<Candidate> result = client.rank(criteria(), 5);

        assertThat(result).hasSize(2);
        assertThat(fake.streamCalls).isEqualTo(1);
    }

    @Test
    void notFoundBecomesNoRankedProducts() {
        fake.error = Status.NOT_FOUND;
        RecommendationClient client = new RecommendationClient(channel, Duration.ofSeconds(2), false);

        assertThatThrownBy(() -> client.rank(criteria(), 5)).isInstanceOf(NoRankedProductsException.class);
    }

    @Test
    void unavailableBecomesUpstreamUnavailable() {
        fake.error = Status.UNAVAILABLE;
        RecommendationClient client = new RecommendationClient(channel, Duration.ofSeconds(2), false);

        assertThatThrownBy(() -> client.rank(criteria(), 5)).isInstanceOf(UpstreamUnavailableException.class);
    }

    /** Faux Recommendation Service (meme contrat que celui de Molka). */
    private static class FakeRecommendationService extends RecommendationServiceGrpc.RecommendationServiceImplBase {
        private RankRequest lastRequest;
        private Status error;
        private int streamCalls;

        @Override
        public void rankProducts(RankRequest request, StreamObserver<RankResponse> observer) {
            lastRequest = request;
            if (error != null) {
                observer.onError(error.asRuntimeException());
                return;
            }
            observer.onNext(RankResponse.newBuilder().addAllRecommendations(RECOMMENDATIONS).build());
            observer.onCompleted();
        }

        @Override
        public void streamRecommendations(RankRequest request, StreamObserver<Recommendation> observer) {
            lastRequest = request;
            streamCalls++;
            if (error != null) {
                observer.onError(error.asRuntimeException());
                return;
            }
            RECOMMENDATIONS.forEach(observer::onNext);
            observer.onCompleted();
        }
    }
}
