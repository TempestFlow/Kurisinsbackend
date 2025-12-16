package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.model.*;
import com.example.kursinisbackend.repos.*;
import com.example.kursinisbackend.services.PricingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * REST Controller for Order operations.
 * Handles order creation, status updates, and order history.
 * Requirement 7: Clients can build cart and place orders
 * Requirement 12: View order history
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrdersRepo ordersRepo;

    @Autowired
    private BasicUserRepository basicUserRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private CuisineRepo cuisineRepo;

    @Autowired
    private PricingService pricingService;

    // ==================== CREATE ORDER ====================

    /**
     * Create a new order (Client places order)
     * POST /api/orders
     * Requirement 7: Clients can order from restaurant
     * Requirement 13: Dynamic pricing applied
     * Requirement 14: Loyalty points earned
     */
    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody OrderRequest orderRequest) {
        try {
            // Validate buyer
            Optional<BasicUser> buyerOpt = basicUserRepository.findById(orderRequest.getBuyerId());
            if (buyerOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Buyer not found"));
            }

            // Validate restaurant
            Optional<Restaurant> restaurantOpt = restaurantRepository.findById(orderRequest.getRestaurantId());
            if (restaurantOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Restaurant not found"));
            }

            // Validate and get cuisine items
            if (orderRequest.getCuisineIds() == null || orderRequest.getCuisineIds().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Order must contain at least one item"));
            }

            List<Cuisine> cuisineItems = new ArrayList<>();
            for (Integer cuisineId : orderRequest.getCuisineIds()) {
                Optional<Cuisine> cuisine = cuisineRepo.findById(cuisineId);
                if (cuisine.isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(errorResponse("Menu item not found with id: " + cuisineId));
                }
                // Verify item belongs to the selected restaurant
                if (cuisine.get().getRestaurant().getId() != orderRequest.getRestaurantId()) {
                    return ResponseEntity.badRequest()
                            .body(errorResponse("Item " + cuisineId + " doesn't belong to selected restaurant"));
                }
                cuisineItems.add(cuisine.get());
            }

            // Calculate base price
            double basePrice = cuisineItems.stream()
                    .mapToDouble(Cuisine::getPrice)
                    .sum();

            // Requirement 13: Apply dynamic pricing (peak hours)
            double finalPrice = pricingService.calculatePrice(basePrice);
            boolean isPeakHour = pricingService.isPeakHour();

            // Requirement 14: Apply loyalty points discount if requested
            BasicUser buyer = buyerOpt.get();
            int pointsUsed = 0;
            double discount = 0;

            if (orderRequest.isUseLoyaltyPoints() && buyer.getLoyaltyPoints() > 0) {
                // 100 points = 1 EUR discount
                int availablePoints = buyer.getLoyaltyPoints();
                int maxPointsToUse = (int) (finalPrice * 100); // Max points that can be used
                pointsUsed = Math.min(availablePoints, maxPointsToUse);
                discount = pointsUsed / 100.0;
                finalPrice -= discount;

                // Deduct points from buyer
                buyer.setLoyaltyPoints(buyer.getLoyaltyPoints() - pointsUsed);
            }

            // Create order
            FoodOrder order = new FoodOrder();
            order.setName(orderRequest.getOrderName() != null ? orderRequest.getOrderName() : "Order #" + System.currentTimeMillis());
            order.setPrice(finalPrice);
            order.setBuyer(buyer);
            order.setRestaurant(restaurantOpt.get());
            order.setCuisineList(cuisineItems);
            order.setOrderStatus(OrderStatus.PENDING);
            order.setDateCreated(LocalDate.now());

            FoodOrder savedOrder = ordersRepo.save(order);

            // Requirement 14: Earn loyalty points (1 point per 1 EUR spent)
            int pointsEarned = (int) Math.floor(finalPrice);
            buyer.setLoyaltyPoints(buyer.getLoyaltyPoints() + pointsEarned);
            basicUserRepository.save(buyer);

            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("orderId", savedOrder.getId());
            response.put("orderName", savedOrder.getName());
            response.put("basePrice", basePrice);
            response.put("isPeakHour", isPeakHour);
            response.put("peakHourSurcharge", isPeakHour ? pricingService.getPeakHourMultiplier() : 1.0);
            response.put("loyaltyPointsUsed", pointsUsed);
            response.put("loyaltyDiscount", discount);
            response.put("finalPrice", finalPrice);
            response.put("loyaltyPointsEarned", pointsEarned);
            response.put("totalLoyaltyPoints", buyer.getLoyaltyPoints());
            response.put("status", savedOrder.getOrderStatus());
            response.put("message", "Order placed successfully!");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating order: " + e.getMessage()));
        }
    }

    // ==================== READ ORDERS ====================

    /**
     * Get order by ID
     * GET /api/orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderById(@PathVariable int id) {
        Optional<FoodOrder> order = ordersRepo.findById(id);
        if (order.isPresent()) {
            return ResponseEntity.ok(order.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorResponse("Order not found with id: " + id));
    }

    /**
     * Get order details with items
     * GET /api/orders/{id}/details
     */
    @GetMapping("/{id}/details")
    public ResponseEntity<?> getOrderDetails(@PathVariable int id) {
        Optional<FoodOrder> orderOpt = ordersRepo.findById(id);
        if (orderOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Order not found"));
        }

        FoodOrder order = orderOpt.get();

        Map<String, Object> details = new HashMap<>();
        details.put("orderId", order.getId());
        details.put("orderName", order.getName());
        details.put("price", order.getPrice());
        details.put("status", order.getOrderStatus());
        details.put("dateCreated", order.getDateCreated());
        details.put("dateUpdated", order.getDateUpdated());

        // Buyer info
        if (order.getBuyer() != null) {
            Map<String, Object> buyer = new HashMap<>();
            buyer.put("id", order.getBuyer().getId());
            buyer.put("name", order.getBuyer().getName());
            buyer.put("phone", order.getBuyer().getPhoneNumber());
            buyer.put("address", order.getBuyer().getAddress());
            details.put("buyer", buyer);
        }

        // Restaurant info
        if (order.getRestaurant() != null) {
            Map<String, Object> restaurant = new HashMap<>();
            restaurant.put("id", order.getRestaurant().getId());
            restaurant.put("name", order.getRestaurant().getName());
            restaurant.put("address", order.getRestaurant().getAddress());
            details.put("restaurant", restaurant);
        }

        // Driver info
        if (order.getDriver() != null) {
            Map<String, Object> driver = new HashMap<>();
            driver.put("id", order.getDriver().getId());
            driver.put("name", order.getDriver().getName());
            driver.put("phone", order.getDriver().getPhoneNumber());
            driver.put("vehicleType", order.getDriver().getVehicleType());
            details.put("driver", driver);
        }

        // Order items
        if (order.getCuisineList() != null) {
            List<Map<String, Object>> items = order.getCuisineList().stream()
                    .map(c -> {
                        Map<String, Object> item = new HashMap<>();
                        item.put("id", c.getId());
                        item.put("name", c.getName());
                        item.put("price", c.getPrice());
                        item.put("spicy", c.isSpicy());
                        item.put("vegan", c.isVegan());
                        return item;
                    })
                    .collect(Collectors.toList());
            details.put("items", items);
        }

        return ResponseEntity.ok(details);
    }

    /**
     * Get all orders with filters
     * GET /api/orders/filter
     * Requirement 4: Filtering by status, date, client, restaurant
     */
    @GetMapping("/filter")
    public ResponseEntity<?> getFilteredOrders(
            @RequestParam(required = false) Integer restaurantId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Integer buyerId,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {

        LocalDate from = dateFrom != null ? LocalDate.parse(dateFrom) : null;
        LocalDate to = dateTo != null ? LocalDate.parse(dateTo) : null;

        List<FoodOrder> orders = ordersRepo.findWithFilters(restaurantId, status, buyerId, from, to);
        return ResponseEntity.ok(orders);
    }

    /**
     * Get orders for a specific buyer (order history)
     * GET /api/orders/buyer/{buyerId}
     * Requirement 12: Clients can view their order history
     */
    @GetMapping("/buyer/{buyerId}")
    public ResponseEntity<?> getBuyerOrders(@PathVariable int buyerId) {
        if (!basicUserRepository.existsById(buyerId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Buyer not found"));
        }

        List<FoodOrder> orders = ordersRepo.getFoodOrdersByBuyer_Id(buyerId);
        return ResponseEntity.ok(orders);
    }

    // ==================== UPDATE ORDER ====================

    /**
     * Mark order as completed
     * PUT /api/orders/{id}/complete
     * Requirement 12: Completed orders have read-only chat
     */
    @PutMapping("/{id}/complete")
    public ResponseEntity<?> completeOrder(@PathVariable int id) {
        try {
            Optional<FoodOrder> orderOpt = ordersRepo.findById(id);
            if (orderOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Order not found"));
            }

            FoodOrder order = orderOpt.get();

            // Can only complete if delivered
            if (order.getOrderStatus() != OrderStatus.DELIVERED) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Order must be DELIVERED before completing. Current status: " + order.getOrderStatus()));
            }

            order.setOrderStatus(OrderStatus.COMPLETED);
            order.setDateUpdated(LocalDate.now());
            ordersRepo.save(order);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("orderId", id);
            response.put("status", OrderStatus.COMPLETED);
            response.put("message", "Order completed! Chat is now read-only.");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error completing order: " + e.getMessage()));
        }
    }

    /**
     * Cancel order (only if PENDING)
     * PUT /api/orders/{id}/cancel
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelOrder(@PathVariable int id) {
        try {
            Optional<FoodOrder> orderOpt = ordersRepo.findById(id);
            if (orderOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Order not found"));
            }

            FoodOrder order = orderOpt.get();

            // Can only cancel if pending
            if (order.getOrderStatus() != OrderStatus.PENDING) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Can only cancel PENDING orders. Current status: " + order.getOrderStatus()));
            }

            // Refund loyalty points if any were used (would need to track this)
            // For now, just delete the order
            ordersRepo.deleteById(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order cancelled successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error cancelling order: " + e.getMessage()));
        }
    }

    // ==================== PRICING INFO ====================

    /**
     * Get current pricing info (for display in app)
     * GET /api/orders/pricing-info
     * Requirement 13: Dynamic pricing visibility
     */
    @GetMapping("/pricing-info")
    public ResponseEntity<?> getPricingInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("isPeakHour", pricingService.isPeakHour());
        info.put("currentMultiplier", pricingService.isPeakHour() ? pricingService.getPeakHourMultiplier() : 1.0);
        info.put("peakHourStart", 11);
        info.put("peakHourEnd", 14);
        info.put("eveningPeakStart", 18);
        info.put("eveningPeakEnd", 21);
        info.put("message", pricingService.isPeakHour() ?
                "Peak hour pricing is active (+20%)" :
                "Regular pricing is active");

        return ResponseEntity.ok(info);
    }

    // ==================== HELPER METHODS ====================

    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }

    // ==================== REQUEST DTO ====================

    /**
     * Request body for creating an order
     */
    public static class OrderRequest {
        private int buyerId;
        private int restaurantId;
        private List<Integer> cuisineIds;
        private String orderName;
        private boolean useLoyaltyPoints;

        // Getters and Setters
        public int getBuyerId() { return buyerId; }
        public void setBuyerId(int buyerId) { this.buyerId = buyerId; }

        public int getRestaurantId() { return restaurantId; }
        public void setRestaurantId(int restaurantId) { this.restaurantId = restaurantId; }

        public List<Integer> getCuisineIds() { return cuisineIds; }
        public void setCuisineIds(List<Integer> cuisineIds) { this.cuisineIds = cuisineIds; }

        public String getOrderName() { return orderName; }
        public void setOrderName(String orderName) { this.orderName = orderName; }

        public boolean isUseLoyaltyPoints() { return useLoyaltyPoints; }
        public void setUseLoyaltyPoints(boolean useLoyaltyPoints) { this.useLoyaltyPoints = useLoyaltyPoints; }
    }
}
