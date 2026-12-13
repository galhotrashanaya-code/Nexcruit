package auth;

import utils.PasswordHasher;

import java.io.Serializable;

/**
 * Abstract base class representing a generic user in the Nexcruit system.
 * Concepts used:
 * - Abstraction (cannot be instantiated directly)
 * - Encapsulation (private variables with getters and setters)
 * - Inheritance (parent class for Candidate, Recruiter, and Admin)
 * - Serializable (allows saving user objects to file)
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    // Private fields for encapsulation
    private String userId;
    private String name;
    private String email;
    private String password; // Stores SHA-256 hash for security
    private String role;     // "CANDIDATE", "RECRUITER", or "ADMIN"
    private boolean deactivated; // Defaults to false so legacy serialized users stay active

    // Constructor to initialize common user data (hashes plain passwords automatically)
    public User(String userId, String name, String email, String password, String role) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        setPassword(password);
        this.role = role;
        this.deactivated = false;
    }

    // Abstract method: Every subclass must implement its own way of showing profile details.
    // Concept used: Polymorphism
    public abstract void displayProfile();

    // Helper method to verify passwords safely using PasswordHasher
    public boolean checkPassword(String inputPassword) {
        return PasswordHasher.verifyPassword(inputPassword, this.password);
    }

    // Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (password == null) {
            this.password = "";
        } else if (PasswordHasher.isHashed(password)) {
            this.password = password;
        } else {
            this.password = PasswordHasher.hashPassword(password);
        }
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return !deactivated;
    }

    public void setActive(boolean active) {
        this.deactivated = !active;
    }

    @Override
    public String toString() {
        return "[" + role + "] ID: " + userId + " | Name: " + name + " | Email: " + email
                + " | Status: " + (isActive() ? "ACTIVE" : "DEACTIVATED");
    }
}
