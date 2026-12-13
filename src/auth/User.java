package auth;

import java.io.Serializable;

/**
 * Abstract base class representing a generic user in the Nexcruit system.
 * Demonstrates Abstraction, Encapsulation, Inheritance, and Wrapper class usage.
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private String userId;
    private String name;
    private String email;
    private String password; // Stored as salted SHA-256 hash
    private String role;
    private Boolean accountActive; // Wrapper class Boolean; null-safe for legacy serialized data

    public User(String userId, String name, String email, String password, String role) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.password = (password != null) ? PasswordHasher.hashPassword(password) : null;
        this.role = role;
        this.accountActive = Boolean.TRUE;
    }

    public abstract void displayProfile();

    /**
     * Verifies an input password against the stored hash.
     * Transparently upgrades legacy plaintext passwords upon successful match.
     */
    public boolean checkPassword(String inputPassword) {
        if (this.password == null || inputPassword == null) {
            return false;
        }
        boolean matched = PasswordHasher.verifyPassword(inputPassword, this.password);
        if (matched && !PasswordHasher.isHashed(this.password)) {
            this.password = PasswordHasher.hashPassword(inputPassword);
        }
        return matched;
    }

    public boolean isActive() {
        // Default null to true so older serialized .dat files remain active
        return accountActive == null || accountActive.booleanValue();
    }

    public void setActive(boolean active) {
        this.accountActive = Boolean.valueOf(active);
    }

    public String getStatusLabel() {
        return isActive() ? "ACTIVE" : "INACTIVE";
    }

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
        this.password = (password != null) ? PasswordHasher.hashPassword(password) : null;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(role).append("] ID: ").append(userId)
          .append(" | Name: ").append(name)
          .append(" | Email: ").append(email)
          .append(" | Status: ").append(getStatusLabel());
        return sb.toString();
    }
}
