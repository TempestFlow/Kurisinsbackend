package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.model.BasicUser;
import com.example.kursinisbackend.repos.BasicUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * REST Controller for Loyalty Points system.
 * Requirement 14: Loyal customer bonus points system
 * 
 * Points are earned when placing orders (1 point per 1 EUR)
 * Points can be redeemed for discounts (100 points = 1 EUR)
 */
@RestController
@RequestMapping("/api/loyalty")
public class LoyaltyController {

    @Autowired
    private BasicUserRepository basicUserRepository;

    // Points conversion rates
    private static final double POINTS_PER_EUR = 1.0;        // Earn 1 point per 1 EUR spent
    private static final double POINTS_TO_EUR = 100.0;       // 100 points = 1 EUR discount

    /**
     * Get user's loyalty points balance
     * GET /api/loyalty/{userId}
     */
    @GetMapping("/{userId}")
    public ResponseEntity<?> getLoyaltyPoints(@PathVariable int userId) {
        Optional<BasicUser> userOpt = basicUserRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("User not found"));
        }

        BasicUser user = userOpt.get();

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("userName", user.getName());
        response.put("loyaltyPoints", user.getLoyaltyPoints());
        response.put("pointsValue", user.getLoyaltyPoints() / POINTS_TO_EUR); // EUR equivalent
        response.put("message", "You have " + user.getLoyaltyPoints() + " points worth €" +
                String.format("%.2f", user.getLoyaltyPoints() / POINTS_TO_EUR));

        return ResponseEntity.ok(response);
    }

    /**
     * Get loyalty program info
     * GET /api/loyalty/info
     */
    @GetMapping("/info")
    public ResponseEntity<?> getLoyaltyInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("programName", "Food Delivery Rewards");
        info.put("earnRate", "1 point per €1 spent");
        info.put("redeemRate", "100 points = €1 discount");
        info.put("pointsPerEur", POINTS_PER_EUR);
        info.put("pointsToEur", POINTS_TO_EUR);
        info.put("minPointsToRedeem", 100);
        info.put("terms", new String[]{
            "Points are earned on every order",
            "Points never expire",
            "Points can be used for discounts on future orders",
            "Maximum discount per order is the order total"
        });

        return ResponseEntity.ok(info);
    }

    /**
     * Calculate potential discount for given points
     * GET /api/loyalty/calculate?points=500
     */
    @GetMapping("/calculate")
    public ResponseEntity<?> calculateDiscount(@RequestParam int points) {
        double discount = points / POINTS_TO_EUR;

        Map<String, Object> response = new HashMap<>();
        response.put("points", points);
        response.put("discountValue", discount);
        response.put("message", points + " points = €" + String.format("%.2f", discount) + " discount");

        return ResponseEntity.ok(response);
    }

    /**
     * Calculate points that would be earned for a given amount
     * GET /api/loyalty/preview?amount=25.50
     */
    @GetMapping("/preview")
    public ResponseEntity<?> previewPointsEarned(@RequestParam double amount) {
        int pointsToEarn = (int) Math.floor(amount * POINTS_PER_EUR);

        Map<String, Object> response = new HashMap<>();
        response.put("orderAmount", amount);
        response.put("pointsToEarn", pointsToEarn);
        response.put("message", "You will earn " + pointsToEarn + " points on this order");

        return ResponseEntity.ok(response);
    }

    /**
     * Admin: Add bonus points to user
     * POST /api/loyalty/{userId}/add
     */
    @PostMapping("/{userId}/add")
    public ResponseEntity<?> addBonusPoints(@PathVariable int userId, @RequestBody PointsRequest request) {
        try {
            Optional<BasicUser> userOpt = basicUserRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("User not found"));
            }

            if (request.getPoints() <= 0) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Points must be positive"));
            }

            BasicUser user = userOpt.get();
            int oldPoints = user.getLoyaltyPoints();
            user.setLoyaltyPoints(oldPoints + request.getPoints());
            basicUserRepository.save(user);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("userId", userId);
            response.put("pointsAdded", request.getPoints());
            response.put("previousBalance", oldPoints);
            response.put("newBalance", user.getLoyaltyPoints());
            response.put("reason", request.getReason() != null ? request.getReason() : "Bonus points");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error adding points: " + e.getMessage()));
        }
    }

    /**
     * Admin: Deduct points from user (for refunds, corrections)
     * POST /api/loyalty/{userId}/deduct
     */
    @PostMapping("/{userId}/deduct")
    public ResponseEntity<?> deductPoints(@PathVariable int userId, @RequestBody PointsRequest request) {
        try {
            Optional<BasicUser> userOpt = basicUserRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("User not found"));
            }

            if (request.getPoints() <= 0) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Points must be positive"));
            }

            BasicUser user = userOpt.get();
            int oldPoints = user.getLoyaltyPoints();

            if (request.getPoints() > oldPoints) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Cannot deduct more points than user has. Current balance: " + oldPoints));
            }

            user.setLoyaltyPoints(oldPoints - request.getPoints());
            basicUserRepository.save(user);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("userId", userId);
            response.put("pointsDeducted", request.getPoints());
            response.put("previousBalance", oldPoints);
            response.put("newBalance", user.getLoyaltyPoints());
            response.put("reason", request.getReason() != null ? request.getReason() : "Points deduction");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deducting points: " + e.getMessage()));
        }
    }

    // ==================== HELPER METHODS ====================

    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }

    // ==================== REQUEST DTO ====================

    public static class PointsRequest {
        private int points;
        private String reason;

        public int getPoints() { return points; }
        public void setPoints(int points) { this.points = points; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
