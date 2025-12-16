package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.model.BasicUser;
import com.example.kursinisbackend.model.Restaurant;
import com.example.kursinisbackend.model.User;
import com.example.kursinisbackend.repos.BasicUserRepository;
import com.example.kursinisbackend.repos.RestaurantRepository;
import com.example.kursinisbackend.repos.UserRepository;
import com.example.kursinisbackend.utils.PasswordUtils;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

@RestController
public class UserController {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BasicUserRepository basicUserRepository;
    @Autowired
    private RestaurantRepository restaurantRepository;

    @GetMapping(value = "/allUsers")
    public @ResponseBody Iterable<User> getAll() {
        return userRepository.findAll();
    }

    @GetMapping(value = "/allRestaurants")
    public @ResponseBody Iterable<Restaurant> getAllRestaurants() {
        return restaurantRepository.findAll();
    }

    /**
     * Validate user credentials with BCrypt password verification.
     * Compatible with desktop app's password hashing.
     * POST /validateUser
     */
    @PostMapping(value = "validateUser")
    public @ResponseBody ResponseEntity<?> getUserByCredentials(@RequestBody String info) {
        try {
            Gson gson = new Gson();
            Properties properties = gson.fromJson(info, Properties.class);
            var login = properties.getProperty("login");
            var password = properties.getProperty("password");
            
            if (login == null || login.isEmpty() || password == null || password.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Login and password are required"));
            }
            
            // Find user by login only
            Optional<User> userOptional = userRepository.findByLogin(login);
            
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(errorResponse("Invalid credentials"));
            }
            
            User user = userOptional.get();
            
            // Verify password using BCrypt
            if (!PasswordUtils.verifyPassword(password, user.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(errorResponse("Invalid credentials"));
            }
            
            // Build response (don't include password!)
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("userType", user.getClass().getSimpleName());
            jsonObject.addProperty("login", user.getLogin());
            jsonObject.addProperty("name", user.getName());
            jsonObject.addProperty("surname", user.getSurname());
            jsonObject.addProperty("id", user.getId());
            jsonObject.addProperty("phoneNumber", user.getPhoneNumber());
            
            // Add address for BasicUser types
            if (user instanceof BasicUser) {
                jsonObject.addProperty("address", ((BasicUser) user).getAddress());
            }

            String json = gson.toJson(jsonObject);
            return ResponseEntity.ok(json);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error validating user: " + e.getMessage()));
        }
    }

    @PutMapping(value = "updateUser")
    public @ResponseBody ResponseEntity<?> updateUser(@RequestBody User user) {
        try {
            Optional<User> existingUser = userRepository.findById(user.getId());
            if (existingUser.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("User not found"));
            }
            
            User existing = existingUser.get();
            
            // Update fields
            if (user.getName() != null) existing.setName(user.getName());
            if (user.getSurname() != null) existing.setSurname(user.getSurname());
            if (user.getPhoneNumber() != null) existing.setPhoneNumber(user.getPhoneNumber());
            
            // Handle password - only update if provided and not already hashed
            if (user.getPassword() != null && !user.getPassword().isEmpty()) {
                if (!PasswordUtils.isHashed(user.getPassword())) {
                    existing.setPassword(PasswordUtils.hashPassword(user.getPassword()));
                }
            }
            
            userRepository.save(existing);
            return ResponseEntity.ok(userRepository.getReferenceById(existing.getId()));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error updating user: " + e.getMessage()));
        }
    }

    @PutMapping(value = "updateUserById/{id}")
    public @ResponseBody ResponseEntity<?> updateUserById(@RequestBody String info, @PathVariable int id) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

            Gson gson = new Gson();
            Properties properties = gson.fromJson(info, Properties.class);
            
            // Update name if provided
            var name = properties.getProperty("name");
            if (name != null && !name.isEmpty()) {
                user.setName(name);
            }
            
            // Update surname if provided
            var surname = properties.getProperty("surname");
            if (surname != null && !surname.isEmpty()) {
                user.setSurname(surname);
            }
            
            // Update phone if provided
            var phone = properties.getProperty("phoneNumber");
            if (phone != null && !phone.isEmpty()) {
                user.setPhoneNumber(phone);
            }

            userRepository.save(user);
            return ResponseEntity.ok(userRepository.getReferenceById(user.getId()));
            
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error updating user: " + e.getMessage()));
        }
    }

    @PostMapping(value = "insertUser")
    public @ResponseBody ResponseEntity<?> createUser(@RequestBody User user) {
        try {
            // Check if login exists
            if (userRepository.findByLogin(user.getLogin()).isPresent()) {
                return ResponseEntity.badRequest().body(errorResponse("Login already exists"));
            }
            
            // Hash password before saving
            user.setPassword(PasswordUtils.hashPassword(user.getPassword()));
            
            userRepository.save(user);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(userRepository.findByLogin(user.getLogin()).orElse(null));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating user: " + e.getMessage()));
        }
    }

    @PostMapping(value = "insertBasic")
    public @ResponseBody ResponseEntity<?> createBasicUser(@RequestBody BasicUser user) {
        try {
            // Check if login exists
            if (userRepository.findByLogin(user.getLogin()).isPresent()) {
                return ResponseEntity.badRequest().body(errorResponse("Login already exists"));
            }
            
            // Hash password before saving
            user.setPassword(PasswordUtils.hashPassword(user.getPassword()));
            
            basicUserRepository.save(user);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(userRepository.findByLogin(user.getLogin()).orElse(null));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating user: " + e.getMessage()));
        }
    }

    @PostMapping(value = "insertBasicUser")
    public @ResponseBody ResponseEntity<?> createClient(@RequestBody BasicUser basicUser) {
        return createBasicUser(basicUser);
    }

    @DeleteMapping(value = "deleteUser/{id}")
    public @ResponseBody ResponseEntity<?> deleteUser(@PathVariable int id) {
        try {
            if (!userRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("User not found with id: " + id));
            }
            
            userRepository.deleteById(id);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "User deleted successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting user: " + e.getMessage()));
        }
    }
    
    // Health check endpoint
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("message", "Food Delivery API is running");
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }
    
    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }
}
