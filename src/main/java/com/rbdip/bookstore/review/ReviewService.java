package com.rbdip.bookstore.review;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ReviewService {

    private static final Logger LOG = LoggerFactory.getLogger(ReviewService.class);

    private final ReviewRepository reviewRepository;
    private final PurchaseLookup purchases;

    public ReviewService(ReviewRepository reviewRepository, PurchaseLookup purchases) {
        this.reviewRepository = reviewRepository;
        this.purchases = purchases;
    }

    public Review addReview(Long productId, String authorName, Integer rating, String comment) {
        boolean verifiedPurchase = authorName != null && purchases.hasPurchased(productId, authorName);
        Review review = new Review(productId, authorName == null ? "anonymous" : authorName, rating, comment);
        Review saved = reviewRepository.save(review);
        if (LOG.isDebugEnabled()) {
            LOG.debug("Review {} purchase verified: {}", saved.getId(), verifiedPurchase);
        }
        return saved;
    }

    public List<Review> listReviews(Long productId) {
        return reviewRepository.findByProductId(productId);
    }
}
