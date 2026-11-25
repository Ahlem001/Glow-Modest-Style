package tn.iit.glow.recommendation.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/** Produit candidat persiste dans la base propre au Recommendation Service. */
@Entity
@Table(name = "recommendation_products")
public class ProductEntity {

    @Id
    @Column(name = "product_id", nullable = false, length = 100)
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false)
    private double price;

    @Column(length = 80)
    private String style;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "recommendation_product_colors",
            joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "color", nullable = false, length = 60)
    @OrderColumn(name = "position_index")
    private List<String> colors = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "recommendation_product_tags",
            joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "tag", nullable = false, length = 80)
    @OrderColumn(name = "position_index")
    private List<String> tags = new ArrayList<>();

    protected ProductEntity() {
    }

    public ProductEntity(String id, String name, String category, double price,
                         String style, List<String> colors, List<String> tags) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.style = style;
        this.colors = colors == null ? new ArrayList<>() : new ArrayList<>(colors);
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
    }

    public Product toProduct() {
        return new Product(id, name, category, price, style,
                List.copyOf(colors), List.copyOf(tags));
    }
}
