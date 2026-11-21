
package com.glowmodest.catalog.product.service;

import com.glowmodest.catalog.common.exception.ResourceNotFoundException;
import com.glowmodest.catalog.product.dto.ProductRequest;
import com.glowmodest.catalog.product.dto.ProductResponse;
import com.glowmodest.catalog.product.entity.Product;
import com.glowmodest.catalog.product.repository.ProductRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        return toResponse(repository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(
            String q,
            String category,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ) {
        return repository.search(
                blankToNull(q),
                blankToNull(category),
                blankToNull(brand),
                minPrice,
                maxPrice,
                pageable
        ).map(this::toResponse);
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findEntity(id);
        apply(product, request);
        return toResponse(repository.save(product));
    }

    public void delete(Long id) {
        repository.delete(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Product requireEntity(Long id) {
        return findEntity(id);
    }

    private Product findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product " + id + " not found")
                );
    }

    private void apply(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setCategory(request.category().trim());
        product.setBrand(request.brand());
        product.setPrice(request.price());

        product.setCurrency(
                request.currency() == null || request.currency().isBlank()
                        ? "TND"
                        : request.currency().toUpperCase()
        );

        product.setImageUrl(request.imageUrl());
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getCategory(),
                p.getBrand(),
                p.getPrice(),
                p.getCurrency(),
                p.getImageUrl(),
                p.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
