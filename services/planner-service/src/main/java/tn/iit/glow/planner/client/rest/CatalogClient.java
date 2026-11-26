package tn.iit.glow.planner.client.rest;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/** Client REST vers le Catalog Service (critique : fournit les produits candidats). */
public class CatalogClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);
    private static final String SERVICE = "Catalog Service";
    private static final int PAGE_SIZE = 100;

    private final RestClient restClient;

    public CatalogClient(RestClient restClient) {
        this.restClient = restClient;
    }

    /** Produits dont le prix est inferieur ou egal au budget. */
    @CircuitBreaker(name = "catalogService", fallbackMethod = "findCandidatesFallback")
    public List<CatalogProductDto> findCandidates(BigDecimal maxPrice) {
        CatalogPageDto page = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/products")
                        .queryParam("maxPrice", maxPrice)
                        .queryParam("size", PAGE_SIZE)
                        .build())
                .retrieve()
                .body(CatalogPageDto.class);
        if (page == null || page.content() == null) {
            return List.of();
        }
        return page.content();
    }

    private List<CatalogProductDto> findCandidatesFallback(BigDecimal maxPrice, Throwable error) {
        log.warn("Appel {} en echec (maxPrice={}) : {}", SERVICE, maxPrice, error.toString());
        throw RestErrors.toPlannerException(error, SERVICE, "CATALOG_UNAVAILABLE");
    }
}
