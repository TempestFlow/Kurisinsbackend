package com.example.kursinisbackend.repos;

import com.example.kursinisbackend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    
    // Find user by login (for authentication)
    Optional<User> findByLogin(String login);
    
    // Legacy method - kept for backwards compatibility but should not be used
    // (plain text password comparison - DEPRECATED)
    @Deprecated
    User getUserByLoginAndPassword(String login, String password);
    
    // Check if login exists
    boolean existsByLogin(String login);
    
    // Find users with filters (Requirement 4)
    @Query("SELECT u FROM User u WHERE " +
           "(:login IS NULL OR LOWER(u.login) LIKE LOWER(CONCAT('%', :login, '%'))) AND " +
           "(:name IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:surname IS NULL OR LOWER(u.surname) LIKE LOWER(CONCAT('%', :surname, '%'))) AND " +
           "(:phone IS NULL OR u.phoneNumber LIKE CONCAT('%', :phone, '%'))")
    List<User> findWithFilters(@Param("login") String login,
                                @Param("name") String name,
                                @Param("surname") String surname,
                                @Param("phone") String phone);
}
