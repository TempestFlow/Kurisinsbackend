package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.dto.ClientDTO;
import com.example.kursinisbackend.model.BasicUser;
import com.example.kursinisbackend.model.FoodOrder;
import com.example.kursinisbackend.repos.BasicUserRepository;
import com.example.kursinisbackend.repos.OrdersRepo;
import com.example.kursinisbackend.utils.PasswordUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * REST Controller for Client (BasicUser) CRUD operations.
 * Fulfills Requirement 4: CRUD for Client
 */
@RestController
@RequestMapping("/api/clients")
public class ClientController {

    @Autowired
    private BasicUserRepository clientRepository;
    
    @Autowired
    private OrdersRepo ordersRepo;

    // ==================== CREATE ====================
    
    /**
     * Create a new client (registration)
     * POST /api/clients
     */
    @PostMapping
    public ResponseEntity<?> createClient(@RequestBody ClientDTO clientDTO) {
        try {
            // Validate required fields
            if (clientDTO.getLogin() == null || clientDTO.getLogin().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Login is required"));
            }
            if (clientDTO.getPassword() == null || clientDTO.getPassword().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Password is required"));
            }
            if (clientDTO.getName() == null || clientDTO.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Name is required"));
            }
            
            // Check if login already exists
            if (clientRepository.existsByLogin(clientDTO.getLogin())) {
                return ResponseEntity.badRequest().body(errorResponse("Login already exists"));
            }
            
            // Create client entity
            BasicUser client = new BasicUser();
            client.setLogin(clientDTO.getLogin().trim());
            client.setPassword(PasswordUtils.hashPassword(clientDTO.getPassword())); // Hash password!
            client.setName(clientDTO.getName().trim());
            client.setSurname(clientDTO.getSurname() != null ? clientDTO.getSurname().trim() : "");
            client.setPhoneNumber(clientDTO.getPhoneNumber());
            client.setAddress(clientDTO.getAddress());
            
            // Save to database
            BasicUser savedClient = clientRepository.save(client);
            
            // Return DTO (without password)
            return ResponseEntity.status(HttpStatus.CREATED).body(ClientDTO.fromEntity(savedClient));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error creating client: " + e.getMessage()));
        }
    }

    // ==================== READ ====================
    
    /**
     * Get all clients
     * GET /api/clients
     */
    @GetMapping
    public ResponseEntity<List<ClientDTO>> getAllClients() {
        List<BasicUser> clients = clientRepository.findAll();
        List<ClientDTO> clientDTOs = clients.stream()
                .map(ClientDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(clientDTOs);
    }
    
    /**
     * Get client by ID
     * GET /api/clients/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getClientById(@PathVariable int id) {
        Optional<BasicUser> client = clientRepository.findById(id);
        if (client.isPresent()) {
            return ResponseEntity.ok(ClientDTO.fromEntity(client.get()));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Client not found with id: " + id));
        }
    }
    
    /**
     * Get clients with filters (Requirement 4 - filtering)
     * GET /api/clients/filter?login=...&name=...&surname=...&phone=...
     */
    @GetMapping("/filter")
    public ResponseEntity<List<ClientDTO>> getClientsFiltered(
            @RequestParam(required = false) String login,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String surname,
            @RequestParam(required = false) String phone) {
        
        List<BasicUser> clients = clientRepository.findWithFilters(login, name, surname, phone);
        List<ClientDTO> clientDTOs = clients.stream()
                .map(ClientDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(clientDTOs);
    }

    // ==================== UPDATE ====================
    
    /**
     * Update client by ID
     * PUT /api/clients/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateClient(@PathVariable int id, @RequestBody ClientDTO clientDTO) {
        try {
            Optional<BasicUser> existingClient = clientRepository.findById(id);
            if (existingClient.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Client not found with id: " + id));
            }
            
            BasicUser client = existingClient.get();
            
            // Update fields if provided
            if (clientDTO.getName() != null && !clientDTO.getName().trim().isEmpty()) {
                client.setName(clientDTO.getName().trim());
            }
            if (clientDTO.getSurname() != null) {
                client.setSurname(clientDTO.getSurname().trim());
            }
            if (clientDTO.getPhoneNumber() != null) {
                client.setPhoneNumber(clientDTO.getPhoneNumber());
            }
            if (clientDTO.getAddress() != null) {
                client.setAddress(clientDTO.getAddress());
            }
            
            // Handle password update (only if new password provided)
            if (clientDTO.getPassword() != null && !clientDTO.getPassword().trim().isEmpty()) {
                // Only hash if it's not already hashed
                if (!PasswordUtils.isHashed(clientDTO.getPassword())) {
                    client.setPassword(PasswordUtils.hashPassword(clientDTO.getPassword()));
                }
            }
            
            // Save updates
            BasicUser updatedClient = clientRepository.save(client);
            
            return ResponseEntity.ok(ClientDTO.fromEntity(updatedClient));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error updating client: " + e.getMessage()));
        }
    }

    // ==================== DELETE ====================
    
    /**
     * Delete client by ID
     * DELETE /api/clients/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteClient(@PathVariable int id) {
        try {
            if (!clientRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Client not found with id: " + id));
            }
            
            clientRepository.deleteById(id);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Client deleted successfully");
            response.put("deletedId", id);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting client: " + e.getMessage()));
        }
    }

    // ==================== CLIENT-SPECIFIC OPERATIONS ====================
    
    /**
     * Get client's order history
     * GET /api/clients/{clientId}/orders
     */
    @GetMapping("/{clientId}/orders")
    public ResponseEntity<?> getClientOrders(@PathVariable int clientId) {
        if (!clientRepository.existsById(clientId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Client not found"));
        }
        
        List<FoodOrder> orders = ordersRepo.getFoodOrdersByBuyer_Id(clientId);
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
