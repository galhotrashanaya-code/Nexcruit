package storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Centralized MySQL Database Configuration loader.
 * Reads credentials safely from Environment Variables or a local gitignored config/db.properties file.
 * NEVER hardcodes database passwords in source code.
 */
public class DatabaseConfig {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/nexcruit_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String CONFIG_PATH = "config" + File.separator + "db.properties";

    private String url;
    private String user;
    private String password;

    public DatabaseConfig() {
        loadConfiguration();
    }

    public void loadConfiguration() {
        this.url = DEFAULT_URL;
        this.user = DEFAULT_USER;
        this.password = "";

        // 1. Check config/db.properties if present locally
        File cfgFile = new File(CONFIG_PATH);
        if (cfgFile.exists()) {
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(cfgFile)) {
                props.load(fis);
                if (props.getProperty("db.url") != null && !props.getProperty("db.url").trim().isEmpty()) {
                    this.url = props.getProperty("db.url").trim();
                }
                if (props.getProperty("db.user") != null && !props.getProperty("db.user").trim().isEmpty()) {
                    this.user = props.getProperty("db.user").trim();
                }
                if (props.getProperty("db.password") != null) {
                    this.password = props.getProperty("db.password");
                }
            } catch (IOException ignored) {
            }
        }

        // 2. Environment variables override file settings
        String envUrl = System.getenv("NEXCRUIT_DB_URL");
        String envUser = System.getenv("NEXCRUIT_DB_USER");
        String envPass = System.getenv("NEXCRUIT_DB_PASSWORD");

        if (envUrl != null && !envUrl.trim().isEmpty()) {
            this.url = envUrl.trim();
        }
        if (envUser != null && !envUser.trim().isEmpty()) {
            this.user = envUser.trim();
        }
        if (envPass != null) {
            this.password = envPass;
        }
    }

    public void setRuntimeCredentials(String url, String user, String password) {
        if (url != null && !url.trim().isEmpty()) {
            this.url = url.trim();
        }
        if (user != null && !user.trim().isEmpty()) {
            this.user = user.trim();
        }
        if (password != null) {
            this.password = password;
        }
    }

    /**
     * Returns server-level URL without database name so CREATE DATABASE IF NOT EXISTS works cleanly.
     */
    public String getServerBaseUrl() {
        int qIdx = url.indexOf('?');
        String params = (qIdx >= 0) ? url.substring(qIdx) : "";
        String base = (qIdx >= 0) ? url.substring(0, qIdx) : url;
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash > "jdbc:mysql://".length()) {
            return base.substring(0, lastSlash + 1) + params;
        }
        return url;
    }

    public String getDatabaseName() {
        int qIdx = url.indexOf('?');
        String base = (qIdx >= 0) ? url.substring(0, qIdx) : url;
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash > "jdbc:mysql://".length() && lastSlash < base.length() - 1) {
            return base.substring(lastSlash + 1);
        }
        return "nexcruit_db";
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    public boolean hasPasswordConfigured() {
        return password != null && !password.isEmpty();
    }
}
