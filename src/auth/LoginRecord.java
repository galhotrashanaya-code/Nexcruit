package auth;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a single login attempt (successful or failed) for audit history.
 * Never stores or displays passwords.
 */
public class LoginRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String recordId;
    private String userId;
    private String username;
    private String role;
    private String loginDateTime;
    private boolean successful;
    private String remarks;

    public LoginRecord(String recordId, String userId, String username, String role,
                       boolean successful, String remarks) {
        this.recordId = recordId;
        this.userId = (userId != null && !userId.trim().isEmpty()) ? userId.trim() : "N/A";
        this.username = (username != null && !username.trim().isEmpty()) ? username.trim().toLowerCase() : "N/A";
        this.role = (role != null && !role.trim().isEmpty()) ? role.trim().toUpperCase() : "UNKNOWN";
        this.loginDateTime = LocalDateTime.now().format(FORMATTER);
        this.successful = successful;
        this.remarks = (remarks != null) ? remarks : "";
    }

    public String getRecordId() {
        return recordId;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public String getLoginDateTime() {
        return loginDateTime;
    }

    public boolean isSuccessful() {
        return successful;
    }

    public String getRemarks() {
        return remarks;
    }

    /**
     * Builds a formatted summary string using StringBuilder (no password data is ever included).
     */
    public String toFormattedSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-9s | %-19s | %-8s | %-24s | %-10s | %-7s | %s",
                recordId,
                loginDateTime,
                userId,
                truncate(username, 24),
                role,
                (successful ? "SUCCESS" : "FAILED"),
                remarks));
        return sb.toString();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength - 3) + "...";
    }

    @Override
    public String toString() {
        return toFormattedSummary();
    }
}
