package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.model.*;
import com.example.kursinisbackend.repos.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/**
 * REST Controller for Reviews and Ratings.
 * Requirement 10: Bidirectional reviews - clients can rate restaurants/drivers,
 * and they can rate clients back.
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewRepo reviewRepo;

    @Autowired
    private BasicUserRepository basicUserRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private OrdersRepo ordersRepo;

    // ==================== CREATE REVIEW ====================

    /**
     * Create a review for a restaurant
     * POST /api/reviews/restaurant/{restaurantId}
     * Requirement 10: Client can leave review about restaurant
     */
    @PostMapping("/restaurant/{restaurantId}")
    public ResponseEntity<?> reviewRestaurant(
            @PathVariable int restaurantId,
            @RequestBody ReviewRequest request) {

        try {
            // Validate restaurant
            Optional<Restaurant> restaurantOpt = restaurantRepository.findById(restaurantId);
            if (restaurantOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Restaurant not found"));
            }

            // Validate reviewer
            Optional<BasicUser> reviewerOpt = basicUserRepository.findById(request.getReviewerId());
            if (reviewerOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Reviewer not found"));
            }

            // Validate rating
            if (request.getRating() < 1 || request.getRating() > 5) {
                return ResponseEntity.badRequest().body(errorResponse("Rating must be between 1 and 5"));
            }

            // Create review
            Review review = new Review();
            review.setRating(request.getRating());
            review.setReviewText(request.getReviewText() != null ? request.getReviewText().trim() : "");
            review.setCommentOwner(reviewerOpt.get());
            review.setFeedbackUser(restaurantOpt.get()); // Restaurant is the one being reviewed
            review.setDateCreated(LocalDate.now());

            Review saved = reviewRepo.save(review);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("reviewId", saved.getId());
            response.put("rating", saved.getRating());
            response.put("message", "Review submitted successfully");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating review: " + e.getMessage()));
        }
    }

    /**
     * Create a review for a driver
     * POST /api/reviews/driver/{driverId}
     * Requirement 10: Client can leave review about driver
     */
    @PostMapping("/driver/{driverId}")
    public ResponseEntity<?> reviewDriver(
            @PathVariable int driverId,
            @RequestBody ReviewRequest request) {

        try {
            // Validate driver
            Optional<Driver> driverOpt = driverRepository.findById(driverId);
            if (driverOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Driver not found"));
            }

            // Validate reviewer
            Optional<BasicUser> reviewerOpt = basicUserRepository.findById(request.getReviewerId());
            if (reviewerOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Reviewer not found"));
            }

            // Validate rating
            if (request.getRating() < 1 || request.getRating() > 5) {
                return ResponseEntity.badRequest().body(errorResponse("Rating must be between 1 and 5"));
            }

            // Create review
            Review review = new Review();
            review.setRating(request.getRating());
            review.setReviewText(request.getReviewText() != null ? request.getReviewText().trim() : "");
            review.setCommentOwner(reviewerOpt.get());
            review.setFeedbackUser(driverOpt.get()); // Driver is the one being reviewed
            review.setDateCreated(LocalDate.now());

            Review saved = reviewRepo.save(review);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("reviewId", saved.getId());
            response.put("rating", saved.getRating());
            response.put("message", "Review submitted successfully");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating review: " + e.getMessage()));
        }
    }

    /**
     * Create a review for a client (bidirectional - driver/restaurant reviews client)
     * POST /api/reviews/client/{clientId}
     * Requirement 10: Bidirectional reviews
     */
    @PostMapping("/client/{clientId}")
    public ResponseEntity<?> reviewClient(
            @PathVariable int clientId,
            @RequestBody ReviewRequest request) {

        try {
            // Validate client being reviewed
            Optional<BasicUser> clientOpt = basicUserRepository.findById(clientId);
            if (clientOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Client not found"));
            }

            // Validate reviewer (driver or restaurant)
            Optional<BasicUser> reviewerOpt = basicUserRepository.findById(request.getReviewerId());
            if (reviewerOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Reviewer not found"));
            }

            BasicUser reviewer = reviewerOpt.get();
            if (!(reviewer instanceof Driver) && !(reviewer instanceof Restaurant)) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Only drivers and restaurants can review clients"));
            }

            // Validate rating
            if (request.getRating() < 1 || request.getRating() > 5) {
                return ResponseEntity.badRequest().body(errorResponse("Rating must be between 1 and 5"));
            }

            // Create review
            Review review = new Review();
            review.setRating(request.getRating());
            review.setReviewText(request.getReviewText() != null ? request.getReviewText().trim() : "");
            review.setCommentOwner(reviewer);
            review.setFeedbackUser(clientOpt.get()); // Client is the one being reviewed
            review.setDateCreated(LocalDate.now());

            Review saved = reviewRepo.save(review);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("reviewId", saved.getId());
            response.put("rating", saved.getRating());
            response.put("message", "Client review submitted successfully");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating review: " + e.getMessage()));
        }
    }

    // ==================== READ REVIEWS ====================

    /**
     * Get reviews for a restaurant
     * GET /api/reviews/restaurant/{restaurantId}
     */
    @GetMapping("/restaurant/{restaurantId}")
    public ResponseEntity<?> getRestaurantReviews(@PathVariable int restaurantId) {
        if (!restaurantRepository.existsById(restaurantId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Restaurant not found"));
        }

        List<Review> reviews = reviewRepo.findByFeedbackUserId(restaurantId);
        return ResponseEntity.ok(buildReviewsResponse(reviews, restaurantId));
    }

    /**
     * Get reviews for a driver
     * GET /api/reviews/driver/{driverId}
     */
    @GetMapping("/driver/{driverId}")
    public ResponseEntity<?> getDriverReviews(@PathVariable int driverId) {
        if (!driverRepository.existsById(driverId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Driver not found"));
        }

        List<Review> reviews = reviewRepo.findByFeedbackUserId(driverId);
        return ResponseEntity.ok(buildReviewsResponse(reviews, driverId));
    }

    /**
     * Get reviews for a client
     * GET /api/reviews/client/{clientId}
     */
    @GetMapping("/client/{clientId}")
    public ResponseEntity<?> getClientReviews(@PathVariable int clientId) {
        if (!basicUserRepository.existsById(clientId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Client not found"));
        }

        List<Review> reviews = reviewRepo.findByFeedbackUserId(clientId);
        return ResponseEntity.ok(buildReviewsResponse(reviews, clientId));
    }

    /**
     * Get reviews written by a user
     * GET /api/reviews/by/{userId}
     */
    @GetMapping("/by/{userId}")
    public ResponseEntity<?> getReviewsByUser(@PathVariable int userId) {
        if (!basicUserRepository.existsById(userId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("User not found"));
        }

        List<Review> reviews = reviewRepo.findByCommentOwnerId(userId);

        List<Map<String, Object>> reviewList = new ArrayList<>();
        for (Review r : reviews) {
            Map<String, Object> reviewData = new HashMap<>();
            reviewData.put("id", r.getId());
            reviewData.put("rating", r.getRating());
            reviewData.put("text", r.getReviewText());
            reviewData.put("dateCreated", r.getDateCreated());
            if (r.getFeedbackUser() != null) {
                reviewData.put("reviewedUserId", r.getFeedbackUser().getId());
                reviewData.put("reviewedUserName", r.getFeedbackUser().getName());
                reviewData.put("reviewedUserType", r.getFeedbackUser().getClass().getSimpleName());
            }
            reviewList.add(reviewData);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("reviewsWritten", reviewList.size());
        response.put("reviews", reviewList);

        return ResponseEntity.ok(response);
    }

    /**
     * Get average rating for a user (restaurant/driver/client)
     * GET /api/reviews/rating/{userId}
     */
    @GetMapping("/rating/{userId}")
    public ResponseEntity<?> getAverageRating(@PathVariable int userId) {
        List<Review> reviews = reviewRepo.findByFeedbackUserId(userId);

        if (reviews.isEmpty()) {
            Map<String, Object> response = new HashMap<>();
            response.put("userId", userId);
            response.put("averageRating", 0);
            response.put("totalReviews", 0);
            response.put("message", "No reviews yet");
            return ResponseEntity.ok(response);
        }

        double average = reviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("averageRating", Math.round(average * 10) / 10.0); // Round to 1 decimal
        response.put("totalReviews", reviews.size());

        return ResponseEntity.ok(response);
    }

    // ==================== DELETE REVIEW ====================

    /**
     * Delete a review (Admin only)
     * DELETE /api/reviews/{reviewId}
     */
    @DeleteMapping("/{reviewId}")
    public ResponseEntity<?> deleteReview(@PathVariable int reviewId) {
        try {
            if (!reviewRepo.existsById(reviewId)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Review not found"));
            }

            reviewRepo.deleteById(reviewId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Review deleted");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting review: " + e.getMessage()));
        }
    }

    // ==================== HELPER METHODS ====================

    private Map<String, Object> buildReviewsResponse(List<Review> reviews, int userId) {
        List<Map<String, Object>> reviewList = new ArrayList<>();

        for (Review r : reviews) {
            Map<String, Object> reviewData = new HashMap<>();
            reviewData.put("id", r.getId());
            reviewData.put("rating", r.getRating());
            reviewData.put("text", r.getReviewText());
            reviewData.put("dateCreated", r.getDateCreated());
            if (r.getCommentOwner() != null) {
                reviewData.put("reviewerId", r.getCommentOwner().getId());
                reviewData.put("reviewerName", r.getCommentOwner().getName());
            }
            reviewList.add(reviewData);
        }

        // Calculate average
        double average = reviews.isEmpty() ? 0 :
                reviews.stream().mapToInt(Review::getRating).average().orElse(0);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("averageRating", Math.round(average * 10) / 10.0);
        response.put("totalReviews", reviews.size());
        response.put("reviews", reviewList);

        return response;
    }

    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }

    // ==================== REQUEST DTO ====================

    public static class ReviewRequest {
        private int reviewerId;
        private int rating;
        private String reviewText;

        public int getReviewerId() { return reviewerId; }
        public void setReviewerId(int reviewerId) { this.reviewerId = reviewerId; }

        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }

        public String getReviewText() { return reviewText; }
        public void setReviewText(String reviewText) { this.reviewText = reviewText; }
    }
}
