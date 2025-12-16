package com.example.kursinisbackend.utils;

import org.springframework.security.crypto.bcrypt.BCrypt;

/**
 * Utility class for password hashing and verification.
 * Uses BCrypt algorithm - compatible with desktop JavaFX app.
 * 
 * REQUIREMENT: Password in database must be hashed
 */
public class PasswordUtils {
    
    // BCrypt work factor (cost). Must match desktop app setting.
    private static final int WORK_FACTOR = 12;
    
    /**
     * Hashes a plain text password using BCrypt.
     * Each call generates a unique salt.
     * 
     * @param plainPassword The plain text password to hash
     * @return The hashed password (60 characters, includes salt)
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(WORK_FACTOR));
    }
    
    /**
     * Verifies a plain text password against a hashed password.
     * 
     * @param plainPassword The plain text password to check
     * @param hashedPassword The hashed password from the database
     * @return true if the password matches, false otherwise
     */
    public static boolean verifyPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            return false;
        }
        if (hashedPassword == null || hashedPassword.isEmpty()) {
            return false;
        }
        
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            // Invalid hash format - might be old plain text password
            // Fall back to plain text comparison for migration
            return plainPassword.equals(hashedPassword);
        }
    }
    
    /**
     * Checks if a password is already hashed (BCrypt format).
     * BCrypt hashes start with "$2a$", "$2b$", or "$2y$" and are 60 chars long.
     * 
     * @param password The password to check
     * @return true if the password appears to be a BCrypt hash
     */
    public static boolean isHashed(String password) {
        if (password == null || password.length() != 60) {
            return false;
        }
        return password.startsWith("$2a$") || 
               password.startsWith("$2b$") || 
               password.startsWith("$2y$");
    }
}
