package tn.iit.glow.recommendation.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.iit.glow.recommendation.model.Product;

@Component
public class CatalogProductSource implements ProductSource {
    private static final ParameterizedTypeReference<CatalogPage<CatalogItem>> PAGE_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    @Autowired
    public CatalogProductSource(
            RestClient.Builder builder,
            @Value("${catalog.url}") String catalogUrl,
            @Value("${catalog.timeout-ms:2000}") int timeoutMillis) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMillis));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMillis));
        this.restClient = builder.clone().baseUrl(catalogUrl).requestFactory(requestFactory).build();
    }

    CatalogProductSource(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<Product> findAll() {
        List<Product> products = new ArrayList<>();
        int pageNumber = 0;
        int totalPages;
        do {
            int currentPage = pageNumber;
            CatalogPage<CatalogItem> page = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/products")
                            .queryParam("page", currentPage)
                            .queryParam("size", 100)
                            .build())
                    .retrieve()
                    .body(PAGE_TYPE);
            if (page == null) {
                return products;
            }
            if (page.content() != null) {
                for (CatalogItem item : page.content()) {
                    if (item.id() != null && item.name() != null && item.category() != null && item.price() != null) {
                        products.add(new Product(
                                item.id().toString(),
                                item.name(),
                                item.category(),
                                item.price().doubleValue(),
                                "",
                                List.of(),
                                List.of()));
                    }
                }
            }
            totalPages = page.totalPages();
            pageNumber++;
        } while (pageNumber < totalPages);
        return products;
    }

    private record CatalogPage<T>(List<T> content, int totalPages) {}

    private record CatalogItem(Long id, String name, String category, BigDecimal price) {}
}
