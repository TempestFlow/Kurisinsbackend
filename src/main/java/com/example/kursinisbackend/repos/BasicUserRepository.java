package com.example.kursinisbackend.repos;

import com.example.kursinisbackend.model.BasicUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BasicUserRepository extends JpaRepository<BasicUser, Integer> {
    
    // Find by login
    Optional<BasicUser> findByLogin(String login);
    
    // Check if login exists
    boolean existsByLogin(String login);
    
    // Find with filters (Requirement 4 - at least 4 criteria)
    @Query("SELECT u FROM BasicUser u WHERE " +
           "(:login IS NULL OR LOWER(u.login) LIKE LOWER(CONCAT('%', :login, '%'))) AND " +
           "(:name IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:surname IS NULL OR LOWER(u.surname) LIKE LOWER(CONCAT('%', :surname, '%'))) AND " +
           "(:phone IS NULL OR u.phoneNumber LIKE CONCAT('%', :phone, '%'))")
    List<BasicUser> findWithFilters(@Param("login") String login,
                                     @Param("name") String name,
                                     @Param("surname") String surname,
                                     @Param("phone") String phone);
    
    // Find by name containing (case-insensitive)
    @Query("SELECT u FROM BasicUser u WHERE LOWER(u.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<BasicUser> findByNameContaining(@Param("name") String name);
    
    // Find by address containing
    @Query("SELECT u FROM BasicUser u WHERE LOWER(u.address) LIKE LOWER(CONCAT('%', :address, '%'))")
    List<BasicUser> findByAddressContaining(@Param("address") String address);
}
