package storage;

import exceptions.InvalidInputException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Handles validated Database & System Backup and Recovery.
 * Module 4 Owner: Sanchi
 */
public class BackupManager {

    private static final String BACKUP_DIR = "backups";
    private static final String MAGIC_HEADER = "NEXCRUIT-BACKUP-V2";

    /**
     * Envelope wrapping DataStore with integrity validation metadata.
     */
    public static class BackupEnvelope implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String header;
        private final String createdAt;
        private final int userCount;
        private final int jobCount;
        private final int applicationCount;
        private final int interviewCount;
        private final DataStore payload;

        public BackupEnvelope(DataStore payload) {
            this.header = MAGIC_HEADER;
            this.createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            this.userCount = payload.getUsers().size();
            this.jobCount = payload.getJobs().size();
            this.applicationCount = payload.getApplications().size();
            this.interviewCount = payload.getInterviews().size();
            this.payload = payload;
        }

        public String getHeader() { return header; }
        public String getCreatedAt() { return createdAt; }
        public int getUserCount() { return userCount; }
        public int getJobCount() { return jobCount; }
        public int getApplicationCount() { return applicationCount; }
        public int getInterviewCount() { return interviewCount; }
        public DataStore getPayload() { return payload; }
    }

    public BackupManager() {
        File dir = new File(BACKUP_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Creates a timestamped validated backup file in backups/.
     */
    public File createBackup(DataStore store) throws IOException, InvalidInputException {
        if (store == null) {
            throw new InvalidInputException("Cannot create backup from null DataStore.");
        }
        File dir = new File(BACKUP_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        File backupFile = new File(BACKUP_DIR + File.separator + "nexcruit_backup_" + ts + ".nbak");
        BackupEnvelope envelope = new BackupEnvelope(store);

        try (FileOutputStream fos = new FileOutputStream(backupFile);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(envelope);
            oos.flush();
        }
        return backupFile;
    }

    /**
     * Validates a backup file before allowing recovery.
     */
    public BackupEnvelope validateBackupFile(String filePath) throws InvalidInputException {
        File file = new File(filePath);
        if (!file.exists() || !file.isFile() || file.length() == 0) {
            throw new InvalidInputException("Backup file does not exist or is empty: " + filePath);
        }

        try (FileInputStream fis = new FileInputStream(file);
             ObjectInputStream ois = new ObjectInputStream(fis)) {
            Object obj = ois.readObject();
            if (!(obj instanceof BackupEnvelope)) {
                throw new InvalidInputException("Invalid backup format: File is not a Nexcruit Backup.");
            }
            BackupEnvelope env = (BackupEnvelope) obj;
            if (!MAGIC_HEADER.equals(env.getHeader()) || env.getPayload() == null) {
                throw new InvalidInputException("Corrupted backup header or missing data payload.");
            }
            return env;
        } catch (IOException | ClassNotFoundException e) {
            throw new InvalidInputException("Backup integrity validation failed: " + e.getMessage());
        }
    }

    /**
     * Recovers DataStore from a validated backup file.
     * Note: Caller must confirm overwrite in console UI before applying recovery.
     */
    public DataStore recoverFromBackup(String filePath) throws InvalidInputException {
        BackupEnvelope env = validateBackupFile(filePath);
        return env.getPayload();
    }

    public ArrayList<File> listAvailableBackups() {
        ArrayList<File> list = new ArrayList<File>();
        File dir = new File(BACKUP_DIR);
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles((d, name) -> name.endsWith(".nbak"));
            if (files != null) {
                for (File f : files) {
                    list.add(f);
                }
            }
        }
        return list;
    }
}
