package tn.iit.glow.recommendation.config;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.iit.glow.recommendation.model.ProductEntity;
import tn.iit.glow.recommendation.repository.ProductJpaRepository;

/** Insere quelques produits de demonstration uniquement si la base est vide. */
@Configuration
public class RecommendationDataInitializer {

    @Bean
    CommandLineRunner seedRecommendationProducts(ProductJpaRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                        new ProductEntity("P1", "Hijab jersey beige", "hijab", 25.0, "casual",
                                List.of("beige"), List.of("quotidien")),
                        new ProductEntity("P2", "Hijab satin noir", "hijab", 45.0, "elegant",
                                List.of("noir"), List.of("soiree", "mariage")),
                        new ProductEntity("P3", "Abaya lin sable", "clothing", 90.0, "casual",
                                List.of("beige", "sable"), List.of("quotidien", "travail")),
                        new ProductEntity("P4", "Robe longue bordeaux", "clothing", 120.0, "elegant",
                                List.of("bordeaux"), List.of("soiree", "mariage")),
                        new ProductEntity("P5", "Serum hydratant", "skincare", 30.0, "natural",
                                List.of(), List.of("quotidien", "routine")),
                        new ProductEntity("P6", "Palette makeup nude", "makeup", 35.0, "natural",
                                List.of("beige", "rose"), List.of("soiree", "quotidien")),
                        new ProductEntity("P7", "Hijab coton blanc", "hijab", 20.0, "casual",
                                List.of("blanc"), List.of("quotidien", "travail"))
                ));
            }
        };
    }
}
