package com.example.kursinisbackend.repos;

import com.example.kursinisbackend.model.Driver;
import com.example.kursinisbackend.model.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Integer> {
    
    // Find driver by login
    Optional<Driver> findByLogin(String login);
    
    // Find drivers by vehicle type
    List<Driver> findByVehicleType(VehicleType vehicleType);
    
    // Find drivers by name (partial match, case-insensitive)
    @Query("SELECT d FROM Driver d WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Driver> findByNameContaining(@Param("name") String name);
    
    // Find drivers by surname (partial match, case-insensitive)
    @Query("SELECT d FROM Driver d WHERE LOWER(d.surname) LIKE LOWER(CONCAT('%', :surname, '%'))")
    List<Driver> findBySurnameContaining(@Param("surname") String surname);
    
    // Check if login already exists
    boolean existsByLogin(String login);
    
    // Find drivers with filtering (for admin)
    @Query("SELECT d FROM Driver d WHERE " +
           "(:login IS NULL OR LOWER(d.login) LIKE LOWER(CONCAT('%', :login, '%'))) AND " +
           "(:name IS NULL OR LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:surname IS NULL OR LOWER(d.surname) LIKE LOWER(CONCAT('%', :surname, '%'))) AND " +
           "(:phone IS NULL OR d.phoneNumber LIKE CONCAT('%', :phone, '%')) AND " +
           "(:vehicleType IS NULL OR d.vehicleType = :vehicleType)")
    List<Driver> findWithFilters(@Param("login") String login,
                                  @Param("name") String name,
                                  @Param("surname") String surname,
                                  @Param("phone") String phone,
                                  @Param("vehicleType") VehicleType vehicleType);
}
