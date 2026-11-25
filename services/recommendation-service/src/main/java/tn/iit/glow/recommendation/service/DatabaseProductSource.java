package tn.iit.glow.recommendation.service;

import java.util.List;
import org.springframework.stereotype.Component;
import tn.iit.glow.recommendation.model.Product;
import tn.iit.glow.recommendation.repository.ProductJpaRepository;

/** Source de produits persistante : le service gRPC lit sa propre base PostgreSQL. */
@Component
public class DatabaseProductSource implements ProductSource {

    private final ProductJpaRepository repository;

    public DatabaseProductSource(ProductJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Product> findAll() {
        return repository.findAll().stream()
                .map(entity -> entity.toProduct())
                .toList();
    }
}
