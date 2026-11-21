package com.glowmodest.favorites;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class FavoritesFeedbackService {

    private final FavoriteRepository favorites;
    private final FeedbackRepository feedbacks;

    public FavoritesFeedbackService(
            FavoriteRepository favorites,
            FeedbackRepository feedbacks) {
        this.favorites = favorites;
        this.feedbacks = feedbacks;
    }

    @Transactional(readOnly = true)
    public List<Favorite> favoritesByUser(Long userId) {
        return favorites.findByUserId(userId);
    }

    public Favorite addFavorite(Favorite favorite) {
        if (favorites.existsByUserIdAndProductId(
                favorite.getUserId(), favorite.getProductId())) {
            throw new IllegalArgumentException(
                    "Product is already in this user's favorites");
        }

        return favorites.save(favorite);
    }

    public void removeFavorite(Long userId, Long productId) {
        if (!favorites.existsByUserIdAndProductId(userId, productId)) {
            throw new NoSuchElementException("Favorite not found");
        }

        favorites.deleteByUserIdAndProductId(userId, productId);
    }

    @Transactional(readOnly = true)
    public List<Feedback> feedbackByProduct(Long productId) {
        return feedbacks.findByProductId(productId);
    }

    @Transactional(readOnly = true)
    public List<Feedback> feedbackByUser(Long userId) {
        return feedbacks.findByUserId(userId);
    }

    public Feedback addFeedback(Feedback feedback) {
        return feedbacks.save(feedback);
    }

    public Feedback updateFeedback(Long id, Feedback feedback) {
        Feedback existing = feedbacks.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("Feedback " + id + " not found"));

        existing.setRating(feedback.getRating());
        existing.setComment(feedback.getComment());

        return feedbacks.save(existing);
    }

    public void deleteFeedback(Long id) {
        if (!feedbacks.existsById(id)) {
            throw new NoSuchElementException("Feedback " + id + " not found");
        }

        feedbacks.deleteById(id);
    }
}
