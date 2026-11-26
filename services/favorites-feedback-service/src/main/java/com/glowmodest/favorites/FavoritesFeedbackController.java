package com.glowmodest.favorites;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/favorites")
public class FavoritesFeedbackController {
    private final FavoritesFeedbackService service;

    public FavoritesFeedbackController(FavoritesFeedbackService service) {
        this.service = service;
    }

    // Favoris
    @GetMapping("/users/{userId}")
    public List<Favorite> favorites(@PathVariable Long userId) {
        return service.favoritesByUser(userId);
    }

    @PostMapping
    public ResponseEntity<Favorite> addFavorite(@Valid @RequestBody Favorite favorite) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addFavorite(favorite));
    }

    @DeleteMapping("/users/{userId}/products/{productId}")
    public ResponseEntity<Void> removeFavorite(@PathVariable Long userId, @PathVariable Long productId) {
        service.removeFavorite(userId, productId);
        return ResponseEntity.noContent().build();
    }

    // Avis et notes
    @GetMapping("/products/{productId}/feedback")
    public List<Feedback> feedbackForProduct(@PathVariable Long productId) {
        return service.feedbackByProduct(productId);
    }

    @GetMapping("/users/{userId}/feedback")
    public List<Feedback> feedbackForUser(@PathVariable Long userId) {
        return service.feedbackByUser(userId);
    }

    @PostMapping("/feedback")
    public ResponseEntity<Feedback> addFeedback(@Valid @RequestBody Feedback feedback) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addFeedback(feedback));
    }

    @PutMapping("/feedback/{id}")
    public Feedback updateFeedback(@PathVariable Long id, @Valid @RequestBody Feedback feedback) {
        return service.updateFeedback(id, feedback);
    }

    @DeleteMapping("/feedback/{id}")
    public ResponseEntity<Void> deleteFeedback(@PathVariable Long id) {
        service.deleteFeedback(id);
        return ResponseEntity.noContent().build();
    }
}
