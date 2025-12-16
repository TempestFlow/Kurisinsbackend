package com.example.kursinisbackend.controllers;

import com.example.kursinisbackend.model.*;
import com.example.kursinisbackend.repos.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * REST Controller for Chat/Messaging operations.
 * Requirement 9: Chat between restaurant, client, and driver
 * Requirement 12: Chat is read-only for completed orders
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatRepo chatRepo;

    @Autowired
    private ReviewRepo reviewRepo;

    @Autowired
    private OrdersRepo ordersRepo;

    @Autowired
    private BasicUserRepository basicUserRepository;

    // ==================== GET CHAT ====================

    /**
     * Get chat for an order
     * GET /api/chat/order/{orderId}
     */
    @GetMapping("/order/{orderId}")
    public ResponseEntity<?> getChatForOrder(@PathVariable int orderId) {
        Optional<FoodOrder> orderOpt = ordersRepo.findById(orderId);
        if (orderOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorResponse("Order not found"));
        }

        FoodOrder order = orderOpt.get();
        Chat chat = chatRepo.getChatByFoodOrder_Id(orderId);

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", orderId);
        response.put("orderStatus", order.getOrderStatus());
        response.put("isReadOnly", order.getOrderStatus() == OrderStatus.COMPLETED);

        if (chat != null) {
            response.put("chatId", chat.getId());
            response.put("chatName", chat.getName());
            response.put("dateCreated", chat.getDateCreated());

            // Get messages
            List<Map<String, Object>> messages = new ArrayList<>();
            if (chat.getMessages() != null) {
                for (Review msg : chat.getMessages()) {
                    Map<String, Object> msgData = new HashMap<>();
                    msgData.put("id", msg.getId());
                    msgData.put("text", msg.getReviewText());
                    msgData.put("dateCreated", msg.getDateCreated());
                    if (msg.getCommentOwner() != null) {
                        msgData.put("senderId", msg.getCommentOwner().getId());
                        msgData.put("senderName", msg.getCommentOwner().getName());
                        msgData.put("senderType", msg.getCommentOwner().getClass().getSimpleName());
                    }
                    messages.add(msgData);
                }
            }
            response.put("messages", messages);
        } else {
            response.put("chatId", null);
            response.put("messages", new ArrayList<>());
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Get messages for an order (simpler endpoint)
     * GET /api/chat/order/{orderId}/messages
     */
    @GetMapping("/order/{orderId}/messages")
    public ResponseEntity<?> getMessagesForOrder(@PathVariable int orderId) {
        Chat chat = chatRepo.getChatByFoodOrder_Id(orderId);

        if (chat == null) {
            return ResponseEntity.ok(new ArrayList<>());
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        if (chat.getMessages() != null) {
            for (Review msg : chat.getMessages()) {
                Map<String, Object> msgData = new HashMap<>();
                msgData.put("id", msg.getId());
                msgData.put("text", msg.getReviewText());
                msgData.put("dateCreated", msg.getDateCreated());
                if (msg.getCommentOwner() != null) {
                    msgData.put("senderId", msg.getCommentOwner().getId());
                    msgData.put("senderName", msg.getCommentOwner().getName());
                    msgData.put("senderType", msg.getCommentOwner().getClass().getSimpleName());
                }
                messages.add(msgData);
            }
        }

        return ResponseEntity.ok(messages);
    }

    // ==================== SEND MESSAGE ====================

    /**
     * Send a message in order chat
     * POST /api/chat/order/{orderId}/send
     * Requirement 9: Restaurant, client, driver can all write
     * Requirement 12: Cannot send if order is completed
     */
    @PostMapping("/order/{orderId}/send")
    public ResponseEntity<?> sendMessage(@PathVariable int orderId, @RequestBody MessageRequest request) {
        try {
            // Validate order exists
            Optional<FoodOrder> orderOpt = ordersRepo.findById(orderId);
            if (orderOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Order not found"));
            }

            FoodOrder order = orderOpt.get();

            // Requirement 12: Chat is read-only for completed orders
            if (order.getOrderStatus() == OrderStatus.COMPLETED) {
                return ResponseEntity.badRequest()
                        .body(errorResponse("Cannot send messages - order is completed. Chat is read-only."));
            }

            // Validate sender
            Optional<BasicUser> senderOpt = basicUserRepository.findById(request.getSenderId());
            if (senderOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Sender not found"));
            }

            // Validate message
            if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Message cannot be empty"));
            }

            // Get or create chat
            Chat chat = chatRepo.getChatByFoodOrder_Id(orderId);
            if (chat == null) {
                chat = new Chat();
                chat.setName("Chat for Order #" + orderId);
                chat.setDateCreated(LocalDate.now());
                chat.setFoodOrder(order);
                chat = chatRepo.save(chat);

                order.setChat(chat);
                ordersRepo.save(order);
            }

            // Create message
            Review message = new Review();
            message.setReviewText(request.getMessage().trim());
            message.setCommentOwner(senderOpt.get());
            message.setChat(chat);
            message.setDateCreated(LocalDate.now());

            reviewRepo.save(message);

            // Response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("messageId", message.getId());
            response.put("chatId", chat.getId());
            response.put("message", "Message sent successfully");

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error sending message: " + e.getMessage()));
        }
    }

    // ==================== ADMIN OPERATIONS ====================

    /**
     * Edit a message (Admin only)
     * PUT /api/chat/messages/{messageId}
     * Requirement 9: Admin can edit messages
     */
    @PutMapping("/messages/{messageId}")
    public ResponseEntity<?> editMessage(@PathVariable int messageId, @RequestBody MessageRequest request) {
        try {
            Optional<Review> messageOpt = reviewRepo.findById(messageId);
            if (messageOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Message not found"));
            }

            Review message = messageOpt.get();

            if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(errorResponse("Message cannot be empty"));
            }

            message.setReviewText(request.getMessage().trim());
            reviewRepo.save(message);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("messageId", messageId);
            response.put("newText", message.getReviewText());
            response.put("message", "Message updated");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error editing message: " + e.getMessage()));
        }
    }

    /**
     * Delete a message (Admin only)
     * DELETE /api/chat/messages/{messageId}
     * Requirement 9: Admin can delete messages
     */
    @DeleteMapping("/messages/{messageId}")
    public ResponseEntity<?> deleteMessage(@PathVariable int messageId) {
        try {
            if (!reviewRepo.existsById(messageId)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Message not found"));
            }

            reviewRepo.deleteById(messageId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Message deleted");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting message: " + e.getMessage()));
        }
    }

    /**
     * Delete entire chat (Admin only)
     * DELETE /api/chat/{chatId}
     */
    @DeleteMapping("/{chatId}")
    public ResponseEntity<?> deleteChat(@PathVariable int chatId) {
        try {
            if (!chatRepo.existsById(chatId)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(errorResponse("Chat not found"));
            }

            chatRepo.deleteById(chatId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Chat deleted");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse("Error deleting chat: " + e.getMessage()));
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

    public static class MessageRequest {
        private int senderId;
        private String message;

        public int getSenderId() { return senderId; }
        public void setSenderId(int senderId) { this.senderId = senderId; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
