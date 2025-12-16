package com.example.kursinisbackend.dto;

import com.example.kursinisbackend.model.Driver;
import com.example.kursinisbackend.model.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Data Transfer Object for Driver.
 * Used to safely transfer driver data without exposing password.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DriverDTO {
    private int id;
    private String login;
    private String name;
    private String surname;
    private String phoneNumber;
    private String address;
    private String licence;
    private LocalDate bDate;
    private VehicleType vehicleType;
    
    // For creating new driver (includes password)
    private String password;
    
    /**
     * Convert Driver entity to DTO (without password)
     */
    public static DriverDTO fromEntity(Driver driver) {
        DriverDTO dto = new DriverDTO();
        dto.setId(driver.getId());
        dto.setLogin(driver.getLogin());
        dto.setName(driver.getName());
        dto.setSurname(driver.getSurname());
        dto.setPhoneNumber(driver.getPhoneNumber());
        dto.setAddress(driver.getAddress());
        dto.setLicence(driver.getLicence());
        dto.setBDate(driver.getBDate());
        dto.setVehicleType(driver.getVehicleType());
        // Password is intentionally NOT included
        return dto;
    }
    
    /**
     * Convert DTO to Driver entity (for create/update)
     */
    public Driver toEntity() {
        Driver driver = new Driver();
        driver.setId(this.id);
        driver.setLogin(this.login);
        driver.setPassword(this.password); // Will be hashed in service
        driver.setName(this.name);
        driver.setSurname(this.surname);
        driver.setPhoneNumber(this.phoneNumber);
        driver.setAddress(this.address);
        driver.setLicence(this.licence);
        driver.setBDate(this.bDate);
        driver.setVehicleType(this.vehicleType);
        return driver;
    }
}
