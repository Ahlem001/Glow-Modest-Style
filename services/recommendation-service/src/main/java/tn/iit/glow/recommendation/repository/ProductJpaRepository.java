package tn.iit.glow.recommendation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.glow.recommendation.model.ProductEntity;

/** Acces aux produits du cache local PostgreSQL du Recommendation Service. */
public interface ProductJpaRepository extends JpaRepository<ProductEntity, String> {
}
