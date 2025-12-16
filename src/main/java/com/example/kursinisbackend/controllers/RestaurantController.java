package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.model.*;
import com.example.kursinisbackend.repos.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * REST Controller for Restaurant operations.
 * Handles menu management and order processing for restaurants.
 */
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private CuisineRepo cuisineRepo;

    @Autowired
    private OrdersRepo ordersRepo;

    // ==================== RESTAURANT CRUD ====================

    /**
     * Get all restaurants
     * GET /api/restaurants
     */
    @GetMapping
    public ResponseEntity<List<Restaurant>> getAllRestaurants() {
        return ResponseEntity.ok(restaurantRepository.findAll());
    }

    /**
     * Get restaurant by ID
     * GET /api/restaurants/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getRestaurantById(@PathVariable int id) {
        Optional<Restaurant> restaurant = restaurantRepository.findById(id);
        if (restaurant.isPresent()) {
            return ResponseEntity.ok(restaurant.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorResponse("Restaurant not found with id: " + id));
    }

    // ==================== MENU MANAGEMENT ====================

    /**
     * Get restaurant's menu
     * GET /api/restaurants/{id}/menu
     * Requirement 7: Clients can see restaurant menu
     */
    @GetMapping("/{id}/menu")
    public ResponseEntity<?> getRestaurantMenu(@PathVariable int id) {
        if (!restaurantRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Restaurant not found"));
        }
        List<Cuisine> menu = cuisineRepo.getCuisineByRestaurantId(id);
        return ResponseEntity.ok(menu);
    }

    /**
     * Add item to restaurant menu
     * POST /api/restaurants/{id}/menu
     * Requirement 5: Restaurants manage their dishes
     */
    @PostMapping("/{id}/menu")
    public ResponseEntity<?> addMenuItem(@PathVariable int id, @RequestBody Cuisine cuisine) {
        try {
            Optional<Restaurant> restaurant = restaurantRepository.findById(id);
            if (restaurant.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Restaurant not found"));
            }

            cuisine.setRestaurant(restaurant.get());
            Cuisine saved = cuisineRepo.save(cuisine);

            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error adding menu item: " + e.getMessage()));
        }
    }

    /**
     * Update menu item
     * PUT /api/restaurants/{restaurantId}/menu/{itemId}
     */
    @PutMapping("/{restaurantId}/menu/{itemId}")
    public ResponseEntity<?> updateMenuItem(@PathVariable int restaurantId,
                                             @PathVariable int itemId,
                                             @RequestBody Cuisine updatedCuisine) {
        try {
            Optional<Cuisine> existing = cuisineRepo.findById(itemId);
            if (existing.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Menu item not found"));
            }

            Cuisine cuisine = existing.get();

            // Verify it belongs to this restaurant
            if (cuisine.getRestaurant().getId() != restaurantId) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(errorResponse("This item doesn't belong to your restaurant"));
            }

            // Update fields
            if (updatedCuisine.getName() != null) cuisine.setName(updatedCuisine.getName());
            if (updatedCuisine.getPrice() != null) cuisine.setPrice(updatedCuisine.getPrice());
            cuisine.setSpicy(updatedCuisine.isSpicy());
            cuisine.setVegan(updatedCuisine.isVegan());

            cuisineRepo.save(cuisine);
            return ResponseEntity.ok(cuisine);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error updating menu item: " + e.getMessage()));
        }
    }

    /**
     * Delete menu item
     * DELETE /api/restaurants/{restaurantId}/menu/{itemId}
     */
    @DeleteMapping("/{restaurantId}/menu/{itemId}")
    public ResponseEntity<?> deleteMenuItem(@PathVariable int restaurantId, @PathVariable int itemId) {
        try {
            Optional<Cuisine> existing = cuisineRepo.findById(itemId);
            if (existing.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Menu item not found"));
            }

            if (existing.get().getRestaurant().getId() != restaurantId) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(errorResponse("This item doesn't belong to your restaurant"));
            }

            cuisineRepo.deleteById(itemId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Menu item deleted");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting menu item: " + e.getMessage()));
        }
    }

    // ==================== ORDER MANAGEMENT ====================

    /**
     * Get restaurant's orders
     * GET /api/restaurants/{id}/orders
     * Requirement 4: Filter by status, time, client
     */
    @GetMapping("/{id}/orders")
    public ResponseEntity<?> getRestaurantOrders(
            @PathVariable int id,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Integer buyerId,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {

        if (!restaurantRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Restaurant not found"));
        }

        LocalDate from = dateFrom != null ? LocalDate.parse(dateFrom) : null;
        LocalDate to = dateTo != null ? LocalDate.parse(dateTo) : null;

        List<FoodOrder> orders = ordersRepo.findWithFilters(id, status, buyerId, from, to);
        return ResponseEntity.ok(orders);
    }

    /**
     * Update order status (Restaurant accepts/processes order)
     * PUT /api/restaurants/{restaurantId}/orders/{orderId}/status
     * Requirement 5: Restaurants accept orders (change status)
     */
    @PutMapping("/{restaurantId}/orders/{orderId}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable int restaurantId,
            @PathVariable int orderId,
            @RequestBody Map<String, String> body) {

        try {
            Optional<FoodOrder> orderOpt = ordersRepo.findById(orderId);
            if (orderOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Order not found"));
            }

            FoodOrder order = orderOpt.get();

            // Verify order belongs to this restaurant
            if (order.getRestaurant().getId() != restaurantId) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(errorResponse("This order doesn't belong to your restaurant"));
            }

            // Requirement 5: Cannot change buyer/driver if order is already taken
            OrderStatus currentStatus = order.getOrderStatus();
            if (currentStatus == OrderStatus.IN_DELIVERY ||
                currentStatus == OrderStatus.DELIVERED ||
                currentStatus == OrderStatus.COMPLETED) {

                return ResponseEntity.badRequest()
                        .body(errorResponse("Cannot modify order - already in delivery or completed"));
            }

            // Update status
            String newStatusStr = body.get("status");
            if (newStatusStr == null) {
                return ResponseEntity.badRequest().body(errorResponse("Status is required"));
            }

            OrderStatus newStatus = OrderStatus.valueOf(newStatusStr.toUpperCase());
            order.setOrderStatus(newStatus);
            order.setDateUpdated(LocalDate.now());

            ordersRepo.save(order);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("orderId", orderId);
            response.put("newStatus", newStatus);
            response.put("message", "Order status updated");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(errorResponse("Invalid status. Valid values: PENDING, SEEN_BY_STAFF, IN_DELIVERY, DELIVERED, COMPLETED"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error updating order: " + e.getMessage()));
        }
    }

    // ==================== HELPER METHODS ====================

    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }
}
