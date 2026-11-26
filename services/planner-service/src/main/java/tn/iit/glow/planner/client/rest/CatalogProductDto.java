package tn.iit.glow.planner.client.rest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** Produit renvoye par GET /api/v1/products (Catalog Service - Mariem). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogProductDto(Long id, String name, String category, String brand, BigDecimal price, String imageUrl) {
}
