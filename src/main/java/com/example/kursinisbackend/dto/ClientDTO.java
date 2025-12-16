package com.example.kursinisbackend.dto;

import com.example.kursinisbackend.model.BasicUser;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data Transfer Object for Client (BasicUser).
 * Used to safely transfer client data without exposing password.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {
    private int id;
    private String login;
    private String name;
    private String surname;
    private String phoneNumber;
    private String address;
    
    // For creating new client (includes password)
    private String password;
    
    /**
     * Convert BasicUser entity to DTO (without password)
     */
    public static ClientDTO fromEntity(BasicUser user) {
        ClientDTO dto = new ClientDTO();
        dto.setId(user.getId());
        dto.setLogin(user.getLogin());
        dto.setName(user.getName());
        dto.setSurname(user.getSurname());
        dto.setPhoneNumber(user.getPhoneNumber());
        dto.setAddress(user.getAddress());
        // Password is intentionally NOT included
        return dto;
    }
    
    /**
     * Convert DTO to BasicUser entity (for create/update)
     */
    public BasicUser toEntity() {
        BasicUser user = new BasicUser();
        user.setId(this.id);
        user.setLogin(this.login);
        user.setPassword(this.password); // Will be hashed in service
        user.setName(this.name);
        user.setSurname(this.surname);
        user.setPhoneNumber(this.phoneNumber);
        user.setAddress(this.address);
        return user;
    }
}
