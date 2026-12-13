package auth;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Stores login activity for auditing by System Administrators.
 * Never stores plain-text passwords.
 */
public class LoginRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private String userId;
    private String userName;
    private String email;
    private String role;
    private String loginDateTime;
    private boolean success;
    private String statusNote;

    public LoginRecord(String userId, String userName, String email, String role, boolean success, String statusNote) {
        this.userId = (userId != null) ? userId : "UNKNOWN";
        this.userName = (userName != null) ? userName : "Unknown";
        this.email = (email != null) ? email : "";
        this.role = (role != null) ? role : "UNKNOWN";
        this.loginDateTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        this.success = success;
        this.statusNote = statusNote;
    }

    public LoginRecord(String userId, String userName, String email, String role,
                       String loginDateTime, boolean success, String statusNote) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.role = role;
        this.loginDateTime = loginDateTime;
        this.success = success;
        this.statusNote = statusNote;
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getLoginDateTime() {
        return loginDateTime;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getStatusNote() {
        return statusNote;
    }

    @Override
    public String toString() {
        return String.format("[%s] %-8s | %-10s | %-24s | %-7s | %s",
                loginDateTime, userId, role, email, (success ? "SUCCESS" : "FAILED"), statusNote);
    }
}
