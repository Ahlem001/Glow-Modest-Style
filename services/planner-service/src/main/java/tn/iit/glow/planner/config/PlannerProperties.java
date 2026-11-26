package tn.iit.glow.planner.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Lie la section "planner:" de application.yml (valeurs injectees par variables d'environnement). */
@ConfigurationProperties(prefix = "planner")
public record PlannerProperties(Clients clients, Generation generation) {

    public record Clients(Rest profile, Rest catalog, Rest favorites, Grpc recommendation, Soap partnerStore) {
    }

    public record Rest(String baseUrl, Duration connectTimeout, Duration readTimeout) {
    }

    public record Grpc(String host, int port, Duration deadline, boolean useStreaming) {
    }

    public record Soap(String baseUrl, String path, Duration connectTimeout, Duration readTimeout) {
    }

    public record Generation(int maxLooks, int maxAlternatives) {
    }
}
