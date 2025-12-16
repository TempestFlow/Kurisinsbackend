package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.dto.DriverDTO;
import com.example.kursinisbackend.model.Driver;
import com.example.kursinisbackend.model.FoodOrder;
import com.example.kursinisbackend.model.OrderStatus;
import com.example.kursinisbackend.model.VehicleType;
import com.example.kursinisbackend.repos.DriverRepository;
import com.example.kursinisbackend.repos.OrdersRepo;
import com.example.kursinisbackend.utils.PasswordUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * REST Controller for Driver CRUD operations.
 * Fulfills Requirement 4: CRUD for Driver
 */
@RestController
@RequestMapping("/api/drivers")
public class DriverController {

    @Autowired
    private DriverRepository driverRepository;
    
    @Autowired
    private OrdersRepo ordersRepo;

    // ==================== CREATE ====================
    
    /**
     * Create a new driver
     * POST /api/drivers
     */
    @PostMapping
    public ResponseEntity<?> createDriver(@RequestBody DriverDTO driverDTO) {
        try {
            // Validate required fields
            if (driverDTO.getLogin() == null || driverDTO.getLogin().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Login is required"));
            }
            if (driverDTO.getPassword() == null || driverDTO.getPassword().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Password is required"));
            }
            if (driverDTO.getName() == null || driverDTO.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Name is required"));
            }
            if (driverDTO.getLicence() == null || driverDTO.getLicence().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Licence is required for drivers"));
            }
            
            // Check if login already exists
            if (driverRepository.existsByLogin(driverDTO.getLogin())) {
                return ResponseEntity.badRequest().body(errorResponse("Login already exists"));
            }
            
            // Create driver entity
            Driver driver = new Driver();
            driver.setLogin(driverDTO.getLogin().trim());
            driver.setPassword(PasswordUtils.hashPassword(driverDTO.getPassword())); // Hash password!
            driver.setName(driverDTO.getName().trim());
            driver.setSurname(driverDTO.getSurname() != null ? driverDTO.getSurname().trim() : "");
            driver.setPhoneNumber(driverDTO.getPhoneNumber());
            driver.setAddress(driverDTO.getAddress());
            driver.setLicence(driverDTO.getLicence().trim());
            driver.setBDate(driverDTO.getBDate());
            driver.setVehicleType(driverDTO.getVehicleType() != null ? driverDTO.getVehicleType() : VehicleType.CAR);
            
            // Save to database
            Driver savedDriver = driverRepository.save(driver);
            
            // Return DTO (without password)
            return ResponseEntity.status(HttpStatus.CREATED).body(DriverDTO.fromEntity(savedDriver));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating driver: " + e.getMessage()));
        }
    }

    // ==================== READ ====================
    
    /**
     * Get all drivers
     * GET /api/drivers
     */
    @GetMapping
    public ResponseEntity<List<DriverDTO>> getAllDrivers() {
        List<Driver> drivers = driverRepository.findAll();
        List<DriverDTO> driverDTOs = drivers.stream()
                .map(DriverDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(driverDTOs);
    }
    
    /**
     * Get driver by ID
     * GET /api/drivers/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getDriverById(@PathVariable int id) {
        Optional<Driver> driver = driverRepository.findById(id);
        if (driver.isPresent()) {
            return ResponseEntity.ok(DriverDTO.fromEntity(driver.get()));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Driver not found with id: " + id));
        }
    }
    
    /**
     * Get drivers with filters (Requirement 4 - filtering)
     * GET /api/drivers/filter?login=...&name=...&surname=...&phone=...&vehicleType=...
     */
    @GetMapping("/filter")
    public ResponseEntity<List<DriverDTO>> getDriversFiltered(
            @RequestParam(required = false) String login,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String surname,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) VehicleType vehicleType) {
        
        List<Driver> drivers = driverRepository.findWithFilters(login, name, surname, phone, vehicleType);
        List<DriverDTO> driverDTOs = drivers.stream()
                .map(DriverDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(driverDTOs);
    }

    // ==================== UPDATE ====================
    
    /**
     * Update driver by ID
     * PUT /api/drivers/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateDriver(@PathVariable int id, @RequestBody DriverDTO driverDTO) {
        try {
            Optional<Driver> existingDriver = driverRepository.findById(id);
            if (existingDriver.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Driver not found with id: " + id));
            }
            
            Driver driver = existingDriver.get();
            
            // Update fields if provided
            if (driverDTO.getName() != null && !driverDTO.getName().trim().isEmpty()) {
                driver.setName(driverDTO.getName().trim());
            }
            if (driverDTO.getSurname() != null) {
                driver.setSurname(driverDTO.getSurname().trim());
            }
            if (driverDTO.getPhoneNumber() != null) {
                driver.setPhoneNumber(driverDTO.getPhoneNumber());
            }
            if (driverDTO.getAddress() != null) {
                driver.setAddress(driverDTO.getAddress());
            }
            if (driverDTO.getLicence() != null) {
                driver.setLicence(driverDTO.getLicence());
            }
            if (driverDTO.getBDate() != null) {
                driver.setBDate(driverDTO.getBDate());
            }
            if (driverDTO.getVehicleType() != null) {
                driver.setVehicleType(driverDTO.getVehicleType());
            }
            
            // Handle password update (only if new password provided)
            if (driverDTO.getPassword() != null && !driverDTO.getPassword().trim().isEmpty()) {
                // Only hash if it's not already hashed
                if (!PasswordUtils.isHashed(driverDTO.getPassword())) {
                    driver.setPassword(PasswordUtils.hashPassword(driverDTO.getPassword()));
                }
            }
            
            // Save updates
            Driver updatedDriver = driverRepository.save(driver);
            
            return ResponseEntity.ok(DriverDTO.fromEntity(updatedDriver));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error updating driver: " + e.getMessage()));
        }
    }

    // ==================== DELETE ====================
    
    /**
     * Delete driver by ID
     * DELETE /api/drivers/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDriver(@PathVariable int id) {
        try {
            if (!driverRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Driver not found with id: " + id));
            }
            
            driverRepository.deleteById(id);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Driver deleted successfully");
            response.put("deletedId", id);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting driver: " + e.getMessage()));
        }
    }

    // ==================== DRIVER-SPECIFIC OPERATIONS ====================
    
    /**
     * Get available orders for pickup (orders with status SEEN_BY_STAFF)
     * GET /api/drivers/available-orders
     */
    @GetMapping("/available-orders")
    public ResponseEntity<List<FoodOrder>> getAvailableOrders() {
        List<FoodOrder> availableOrders = ordersRepo.findByOrderStatus(OrderStatus.SEEN_BY_STAFF);
        return ResponseEntity.ok(availableOrders);
    }
    
    /**
     * Driver picks up an order
     * PUT /api/drivers/{driverId}/pickup/{orderId}
     */
    @PutMapping("/{driverId}/pickup/{orderId}")
    public ResponseEntity<?> pickupOrder(@PathVariable int driverId, @PathVariable int orderId) {
        try {
            Optional<Driver> driver = driverRepository.findById(driverId);
            if (driver.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Driver not found"));
            }
            
            Optional<FoodOrder> order = ordersRepo.findById(orderId);
            if (order.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Order not found"));
            }
            
            FoodOrder foodOrder = order.get();
            
            // Check if order can be picked up
            if (foodOrder.getOrderStatus() != OrderStatus.SEEN_BY_STAFF) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Order cannot be picked up. Current status: " + foodOrder.getOrderStatus()));
            }
            
            // Assign driver and update status
            foodOrder.setDriver(driver.get());
            foodOrder.setOrderStatus(OrderStatus.IN_DELIVERY);
            foodOrder.setDateUpdated(LocalDate.now());
            
            ordersRepo.save(foodOrder);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order picked up successfully");
            response.put("orderId", orderId);
            response.put("driverId", driverId);
            response.put("newStatus", OrderStatus.IN_DELIVERY);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error picking up order: " + e.getMessage()));
        }
    }
    
    /**
     * Driver marks order as delivered
     * PUT /api/drivers/{driverId}/deliver/{orderId}
     */
    @PutMapping("/{driverId}/deliver/{orderId}")
    public ResponseEntity<?> deliverOrder(@PathVariable int driverId, @PathVariable int orderId) {
        try {
            Optional<FoodOrder> order = ordersRepo.findById(orderId);
            if (order.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Order not found"));
            }
            
            FoodOrder foodOrder = order.get();
            
            // Verify this driver is assigned to the order
            if (foodOrder.getDriver() == null || foodOrder.getDriver().getId() != driverId) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("This order is not assigned to you"));
            }
            
            // Check if order is in delivery
            if (foodOrder.getOrderStatus() != OrderStatus.IN_DELIVERY) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Order is not in delivery. Current status: " + foodOrder.getOrderStatus()));
            }
            
            // Mark as delivered
            foodOrder.setOrderStatus(OrderStatus.DELIVERED);
            foodOrder.setDateUpdated(LocalDate.now());
            
            ordersRepo.save(foodOrder);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order delivered successfully");
            response.put("orderId", orderId);
            response.put("newStatus", OrderStatus.DELIVERED);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error delivering order: " + e.getMessage()));
        }
    }
    
    /**
     * Get orders assigned to a driver
     * GET /api/drivers/{driverId}/orders
     */
    @GetMapping("/{driverId}/orders")
    public ResponseEntity<?> getDriverOrders(@PathVariable int driverId) {
        if (!driverRepository.existsById(driverId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Driver not found"));
        }
        
        List<FoodOrder> orders = ordersRepo.findByDriverId(driverId);
        return ResponseEntity.ok(orders);
    }
    
    // ==================== HELPER METHODS ====================
    
    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }
}
