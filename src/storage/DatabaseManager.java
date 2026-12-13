package storage;

import applications.Application;
import auth.Admin;
import auth.Candidate;
import auth.LoginRecord;
import auth.Recruiter;
import auth.User;
import exceptions.DatabaseException;
import interviews.Interview;
import interviews.InterviewRound;
import interviews.InterviewStatus;
import jobs.Job;
import notifications.Notification;
import prep.PrepRound;
import prep.PreparationResult;
import utils.ApplicationStatus;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.Map;

/**
 * Shared MySQL & JDBC Integration Manager for all four Nexcruit modules.
 * Module 4 Owner: Sanchi
 *
 * Concepts used:
 * - Static initialization block for checking JDBC Driver availability
 * - Connection, Statement, PreparedStatement, ResultSet, SQLException handling
 * - Transactions (setAutoCommit(false), commit(), rollback())
 * - CRUD operations across all 12 tables
 */
public class DatabaseManager {

    private static boolean driverAvailable = false;

    // Static block loads MySQL Connector/J driver if present on classpath
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            driverAvailable = true;
        } catch (ClassNotFoundException e) {
            driverAvailable = false;
        }
    }

    private final DatabaseConfig config;

    public DatabaseManager(DatabaseConfig config) {
        this.config = (config != null) ? config : new DatabaseConfig();
    }

    public static boolean isDriverAvailable() {
        return driverAvailable;
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    /**
     * Opens a JDBC Connection to the target database.
     */
    public Connection getConnection() throws DatabaseException {
        if (!driverAvailable) {
            throw new DatabaseException("MySQL JDBC driver (com.mysql.cj.jdbc.Driver) not found on classpath. Include lib/mysql-connector-j-*.jar.");
        }
        try {
            return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
        } catch (SQLException e) {
            throw new DatabaseException("Failed to connect to MySQL database: " + e.getMessage(), e);
        }
    }

    /**
     * Verifies MySQL server connectivity and initializes database + all tables.
     */
    public boolean testAndInitializeSchema() throws DatabaseException {
        if (!driverAvailable) {
            throw new DatabaseException("MySQL JDBC Driver not loaded.");
        }
        String dbName = config.getDatabaseName();
        try (Connection serverConn = DriverManager.getConnection(config.getServerBaseUrl(), config.getUser(), config.getPassword());
             Statement stmt = serverConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName + "`");
        } catch (SQLException e) {
            throw new DatabaseException("Could not connect to MySQL server: " + e.getMessage(), e);
        }

        createAllTables();
        return true;
    }

    /**
     * Creates all 12 normalized tables inside the shared Nexcruit database.
     */
    public void createAllTables() throws DatabaseException {
        String[] ddlStatements = new String[]{
                "CREATE TABLE IF NOT EXISTS users ("
                        + "user_id VARCHAR(30) PRIMARY KEY, "
                        + "name VARCHAR(120) NOT NULL, "
                        + "email VARCHAR(150) NOT NULL UNIQUE, "
                        + "password_hash VARCHAR(128) NOT NULL, "
                        + "role VARCHAR(20) NOT NULL, "
                        + "is_active BOOLEAN NOT NULL DEFAULT TRUE, "
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",

                "CREATE TABLE IF NOT EXISTS candidates ("
                        + "candidate_id VARCHAR(30) PRIMARY KEY, "
                        + "phone VARCHAR(30), "
                        + "education VARCHAR(150), "
                        + "cgpa DOUBLE NOT NULL DEFAULT 0.0, "
                        + "experience_years INT NOT NULL DEFAULT 0, "
                        + "skills_csv TEXT, "
                        + "FOREIGN KEY (candidate_id) REFERENCES users(user_id) ON DELETE CASCADE)",

                "CREATE TABLE IF NOT EXISTS recruiters ("
                        + "recruiter_id VARCHAR(30) PRIMARY KEY, "
                        + "company_name VARCHAR(150) NOT NULL, "
                        + "department VARCHAR(120), "
                        + "contact_number VARCHAR(30), "
                        + "FOREIGN KEY (recruiter_id) REFERENCES users(user_id) ON DELETE CASCADE)",

                "CREATE TABLE IF NOT EXISTS jobs ("
                        + "job_id VARCHAR(30) PRIMARY KEY, "
                        + "recruiter_id VARCHAR(30) NOT NULL, "
                        + "title VARCHAR(150) NOT NULL, "
                        + "company VARCHAR(150) NOT NULL, "
                        + "description TEXT, "
                        + "required_skills_csv TEXT, "
                        + "min_cgpa DOUBLE NOT NULL DEFAULT 0.0, "
                        + "min_experience INT NOT NULL DEFAULT 0, "
                        + "location VARCHAR(120), "
                        + "active BOOLEAN NOT NULL DEFAULT TRUE, "
                        + "posted_date VARCHAR(25))",

                "CREATE TABLE IF NOT EXISTS skills ("
                        + "skill_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "skill_name VARCHAR(80) NOT NULL, "
                        + "entity_type VARCHAR(20) NOT NULL, "
                        + "entity_id VARCHAR(30) NOT NULL, "
                        + "UNIQUE KEY uq_skill_entity (skill_name, entity_type, entity_id))",

                "CREATE TABLE IF NOT EXISTS applications ("
                        + "application_id VARCHAR(30) PRIMARY KEY, "
                        + "job_id VARCHAR(30) NOT NULL, "
                        + "candidate_id VARCHAR(30) NOT NULL, "
                        + "application_date VARCHAR(25), "
                        + "status VARCHAR(30) NOT NULL, "
                        + "match_score DOUBLE NOT NULL DEFAULT 0.0, "
                        + "cgpa_eligible BOOLEAN NOT NULL DEFAULT TRUE, "
                        + "remarks TEXT, "
                        + "status_history TEXT, "
                        + "UNIQUE KEY uq_cand_job (candidate_id, job_id))",

                "CREATE TABLE IF NOT EXISTS interviews ("
                        + "interview_id VARCHAR(30) PRIMARY KEY, "
                        + "application_id VARCHAR(30) NOT NULL, "
                        + "candidate_id VARCHAR(30) NOT NULL, "
                        + "job_id VARCHAR(30) NOT NULL, "
                        + "recruiter_id VARCHAR(30) NOT NULL, "
                        + "round VARCHAR(40) NOT NULL, "
                        + "scheduled_datetime VARCHAR(50) NOT NULL, "
                        + "mode VARCHAR(120), "
                        + "status VARCHAR(30) NOT NULL, "
                        + "performance_rating INT DEFAULT 0, "
                        + "feedback TEXT, "
                        + "interview_history TEXT)",

                "CREATE TABLE IF NOT EXISTS match_results ("
                        + "application_id VARCHAR(30) PRIMARY KEY, "
                        + "candidate_id VARCHAR(30) NOT NULL, "
                        + "job_id VARCHAR(30) NOT NULL, "
                        + "match_percentage DOUBLE NOT NULL, "
                        + "weighted_score DOUBLE NOT NULL, "
                        + "cgpa_eligible BOOLEAN NOT NULL, "
                        + "matched_skills TEXT, "
                        + "missing_skills TEXT, "
                        + "evaluated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",

                "CREATE TABLE IF NOT EXISTS preparation_results ("
                        + "result_id VARCHAR(30) PRIMARY KEY, "
                        + "candidate_id VARCHAR(30) NOT NULL, "
                        + "job_id VARCHAR(30) NOT NULL, "
                        + "job_title VARCHAR(150), "
                        + "round VARCHAR(40) NOT NULL, "
                        + "total_questions INT NOT NULL, "
                        + "correct_answers INT NOT NULL, "
                        + "marks_obtained INT NOT NULL, "
                        + "max_marks INT NOT NULL, "
                        + "percentage DOUBLE NOT NULL, "
                        + "performance_level VARCHAR(100), "
                        + "weak_skills TEXT, "
                        + "attempt_datetime VARCHAR(40))",

                "CREATE TABLE IF NOT EXISTS login_history ("
                        + "log_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "user_id VARCHAR(30), "
                        + "user_name VARCHAR(120), "
                        + "email VARCHAR(150) NOT NULL, "
                        + "role VARCHAR(20), "
                        + "login_datetime VARCHAR(40) NOT NULL, "
                        + "success BOOLEAN NOT NULL, "
                        + "status_note VARCHAR(255))",

                "CREATE TABLE IF NOT EXISTS notifications ("
                        + "notification_id VARCHAR(30) PRIMARY KEY, "
                        + "user_id VARCHAR(30) NOT NULL, "
                        + "title VARCHAR(150) NOT NULL, "
                        + "message TEXT NOT NULL, "
                        + "created_at VARCHAR(40), "
                        + "is_read BOOLEAN NOT NULL DEFAULT FALSE)",

                "CREATE TABLE IF NOT EXISTS favourite_jobs ("
                        + "candidate_id VARCHAR(30) NOT NULL, "
                        + "job_id VARCHAR(30) NOT NULL, "
                        + "PRIMARY KEY (candidate_id, job_id))"
        };

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            for (String ddl : ddlStatements) {
                stmt.executeUpdate(ddl);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create tables: " + e.getMessage(), e);
        }
    }

    /**
     * Saves the entire DataStore into MySQL atomically inside a single database transaction.
     */
    public void syncDataStoreToDatabase(DataStore store) throws DatabaseException {
        if (store == null) return;
        createAllTables();

        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false); // Start ACID Transaction

            saveUsersBatch(conn, store.getUsers());
            saveJobsBatch(conn, store.getJobs());
            saveApplicationsBatch(conn, store.getApplications());
            saveInterviewsBatch(conn, store.getInterviews());
            savePreparationResultsBatch(conn, store.getPreparationResults());
            saveNotificationsBatch(conn, store.getNotifications());
            saveFavouritesBatch(conn, store.getFavouriteJobs());
            saveLoginHistoryBatch(conn, store.getLoginHistory());

            conn.commit();
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new DatabaseException("Transaction rolled back during DB sync: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private void saveUsersBatch(Connection conn, ArrayList<User> users) throws SQLException {
        String userSql = "INSERT INTO users (user_id, name, email, password_hash, role, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "name=VALUES(name), email=VALUES(email), password_hash=VALUES(password_hash), "
                + "role=VALUES(role), is_active=VALUES(is_active)";

        String candSql = "INSERT INTO candidates (candidate_id, phone, education, cgpa, experience_years, skills_csv) "
                + "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "phone=VALUES(phone), education=VALUES(education), cgpa=VALUES(cgpa), "
                + "experience_years=VALUES(experience_years), skills_csv=VALUES(skills_csv)";

        String recSql = "INSERT INTO recruiters (recruiter_id, company_name, department, contact_number) "
                + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "company_name=VALUES(company_name), department=VALUES(department), contact_number=VALUES(contact_number)";

        String skillSql = "INSERT IGNORE INTO skills (skill_name, entity_type, entity_id) VALUES (?, ?, ?)";

        try (PreparedStatement psUser = conn.prepareStatement(userSql);
             PreparedStatement psCand = conn.prepareStatement(candSql);
             PreparedStatement psRec = conn.prepareStatement(recSql);
             PreparedStatement psSkill = conn.prepareStatement(skillSql)) {

            for (User u : users) {
                psUser.setString(1, u.getUserId());
                psUser.setString(2, u.getName());
                psUser.setString(3, u.getEmail());
                psUser.setString(4, u.getPassword());
                psUser.setString(5, u.getRole());
                psUser.setBoolean(6, u.isActive());
                psUser.executeUpdate();

                if (u instanceof Candidate) {
                    Candidate c = (Candidate) u;
                    psCand.setString(1, c.getUserId());
                    psCand.setString(2, c.getPhone());
                    psCand.setString(3, c.getEducation());
                    psCand.setDouble(4, c.getCgpa());
                    psCand.setInt(5, c.getExperienceYears());
                    psCand.setString(6, String.join(",", c.getSkills()));
                    psCand.executeUpdate();

                    for (String sk : c.getSkills()) {
                        psSkill.setString(1, sk);
                        psSkill.setString(2, "CANDIDATE");
                        psSkill.setString(3, c.getUserId());
                        psSkill.executeUpdate();
                    }
                } else if (u instanceof Recruiter) {
                    Recruiter r = (Recruiter) u;
                    psRec.setString(1, r.getUserId());
                    psRec.setString(2, r.getCompanyName());
                    psRec.setString(3, r.getDepartment());
                    psRec.setString(4, r.getContactNumber());
                    psRec.executeUpdate();
                }
            }
        }
    }

    private void saveJobsBatch(Connection conn, ArrayList<Job> jobs) throws SQLException {
        String jobSql = "INSERT INTO jobs (job_id, recruiter_id, title, company, description, required_skills_csv, min_cgpa, min_experience, location, active, posted_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "title=VALUES(title), company=VALUES(company), description=VALUES(description), "
                + "required_skills_csv=VALUES(required_skills_csv), min_cgpa=VALUES(min_cgpa), "
                + "min_experience=VALUES(min_experience), location=VALUES(location), active=VALUES(active)";

        String skillSql = "INSERT IGNORE INTO skills (skill_name, entity_type, entity_id) VALUES (?, ?, ?)";

        try (PreparedStatement psJob = conn.prepareStatement(jobSql);
             PreparedStatement psSkill = conn.prepareStatement(skillSql)) {
            for (Job j : jobs) {
                psJob.setString(1, j.getJobId());
                psJob.setString(2, j.getRecruiterId());
                psJob.setString(3, j.getTitle());
                psJob.setString(4, j.getCompany());
                psJob.setString(5, j.getDescription());
                psJob.setString(6, String.join(",", j.getRequiredSkills()));
                psJob.setDouble(7, j.getMinCgpa());
                psJob.setInt(8, j.getMinExperience());
                psJob.setString(9, j.getLocation());
                psJob.setBoolean(10, j.isActive());
                psJob.setString(11, j.getPostedDate());
                psJob.executeUpdate();

                for (String sk : j.getRequiredSkills()) {
                    psSkill.setString(1, sk);
                    psSkill.setString(2, "JOB");
                    psSkill.setString(3, j.getJobId());
                    psSkill.executeUpdate();
                }
            }
        }
    }

    private void saveApplicationsBatch(Connection conn, ArrayList<Application> apps) throws SQLException {
        String appSql = "INSERT INTO applications (application_id, job_id, candidate_id, application_date, status, match_score, cgpa_eligible, remarks, status_history) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "status=VALUES(status), match_score=VALUES(match_score), cgpa_eligible=VALUES(cgpa_eligible), "
                + "remarks=VALUES(remarks), status_history=VALUES(status_history)";

        String mrSql = "INSERT INTO match_results (application_id, candidate_id, job_id, match_percentage, weighted_score, cgpa_eligible, matched_skills, missing_skills) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "match_percentage=VALUES(match_percentage), cgpa_eligible=VALUES(cgpa_eligible)";

        try (PreparedStatement psApp = conn.prepareStatement(appSql);
             PreparedStatement psMr = conn.prepareStatement(mrSql)) {
            for (Application a : apps) {
                psApp.setString(1, a.getApplicationId());
                psApp.setString(2, a.getJobId());
                psApp.setString(3, a.getCandidateId());
                psApp.setString(4, a.getApplicationDate());
                psApp.setString(5, a.getStatus().name());
                psApp.setDouble(6, a.getMatchScore());
                psApp.setBoolean(7, a.isCgpaEligible());
                psApp.setString(8, a.getRemarks());
                psApp.setString(9, String.join(";;", a.getStatusHistory()));
                psApp.executeUpdate();

                psMr.setString(1, a.getApplicationId());
                psMr.setString(2, a.getCandidateId());
                psMr.setString(3, a.getJobId());
                psMr.setDouble(4, a.getMatchScore());
                psMr.setDouble(5, a.getMatchScore());
                psMr.setBoolean(6, a.isCgpaEligible());
                psMr.setString(7, a.getRemarks());
                psMr.setString(8, "");
                psMr.executeUpdate();
            }
        }
    }

    private void saveInterviewsBatch(Connection conn, ArrayList<Interview> interviews) throws SQLException {
        String sql = "INSERT INTO interviews (interview_id, application_id, candidate_id, job_id, recruiter_id, round, scheduled_datetime, mode, status, performance_rating, feedback, interview_history) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "status=VALUES(status), performance_rating=VALUES(performance_rating), feedback=VALUES(feedback), interview_history=VALUES(interview_history)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Interview i : interviews) {
                ps.setString(1, i.getInterviewId());
                ps.setString(2, i.getApplicationId());
                ps.setString(3, i.getCandidateId());
                ps.setString(4, i.getJobId());
                ps.setString(5, i.getRecruiterId());
                ps.setString(6, i.getRound().name());
                ps.setString(7, i.getScheduledDateTime());
                ps.setString(8, i.getMode());
                ps.setString(9, i.getStatus().name());
                ps.setInt(10, i.getPerformanceRating());
                ps.setString(11, i.getFeedback());
                ps.setString(12, String.join(";;", i.getInterviewHistory()));
                ps.executeUpdate();
            }
        }
    }

    private void savePreparationResultsBatch(Connection conn, ArrayList<PreparationResult> results) throws SQLException {
        String sql = "INSERT INTO preparation_results (result_id, candidate_id, job_id, job_title, round, total_questions, correct_answers, marks_obtained, max_marks, percentage, performance_level, weak_skills, attempt_datetime) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "marks_obtained=VALUES(marks_obtained), percentage=VALUES(percentage)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (PreparationResult r : results) {
                ps.setString(1, r.getResultId());
                ps.setString(2, r.getCandidateId());
                ps.setString(3, r.getJobId());
                ps.setString(4, r.getJobTitle());
                ps.setString(5, r.getRound().name());
                ps.setInt(6, r.getTotalQuestions());
                ps.setInt(7, r.getCorrectAnswers());
                ps.setInt(8, r.getMarksObtained());
                ps.setInt(9, r.getMaxMarks());
                ps.setDouble(10, r.getPercentage());
                ps.setString(11, r.getPerformanceLevel());
                ps.setString(12, String.join(",", r.getWeakSkills()));
                ps.setString(13, r.getAttemptDateTime());
                ps.executeUpdate();
            }
        }
    }

    private void saveNotificationsBatch(Connection conn, ArrayList<Notification> notifications) throws SQLException {
        String sql = "INSERT INTO notifications (notification_id, user_id, title, message, created_at, is_read) "
                + "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE is_read=VALUES(is_read)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Notification n : notifications) {
                ps.setString(1, n.getNotificationId());
                ps.setString(2, n.getUserId());
                ps.setString(3, n.getTitle());
                ps.setString(4, n.getMessage());
                ps.setString(5, n.getCreatedAt());
                ps.setBoolean(6, n.isRead());
                ps.executeUpdate();
            }
        }
    }

    private void saveFavouritesBatch(Connection conn, HashMap<String, LinkedHashSet<String>> favsMap) throws SQLException {
        try (Statement clearStmt = conn.createStatement()) {
            clearStmt.executeUpdate("DELETE FROM favourite_jobs");
        }
        String sql = "INSERT IGNORE INTO favourite_jobs (candidate_id, job_id) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<String, LinkedHashSet<String>> entry : favsMap.entrySet()) {
                for (String jobId : entry.getValue()) {
                    ps.setString(1, entry.getKey());
                    ps.setString(2, jobId);
                    ps.executeUpdate();
                }
            }
        }
    }

    private void saveLoginHistoryBatch(Connection conn, ArrayList<LoginRecord> history) throws SQLException {
        try (Statement clearStmt = conn.createStatement()) {
            clearStmt.executeUpdate("DELETE FROM login_history");
        }
        String sql = "INSERT INTO login_history (user_id, user_name, email, role, login_datetime, success, status_note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (LoginRecord rec : history) {
                ps.setString(1, rec.getUserId());
                ps.setString(2, rec.getUserName());
                ps.setString(3, rec.getEmail());
                ps.setString(4, rec.getRole());
                ps.setString(5, rec.getLoginDateTime());
                ps.setBoolean(6, rec.isSuccess());
                ps.setString(7, rec.getStatusNote());
                ps.executeUpdate();
            }
        }
    }

    /**
     * Loads complete DataStore state back from MySQL using SELECT queries & ResultSets.
     */
    public DataStore loadDataStoreFromDatabase() throws DatabaseException {
        DataStore store = new DataStore();
        try (Connection conn = getConnection()) {
            // 1. Load Users (Candidates, Recruiters, Admins)
            String userSql = "SELECT u.*, c.phone, c.education, c.cgpa, c.experience_years, c.skills_csv, "
                    + "r.company_name, r.department, r.contact_number "
                    + "FROM users u "
                    + "LEFT JOIN candidates c ON u.user_id = c.candidate_id "
                    + "LEFT JOIN recruiters r ON u.user_id = r.recruiter_id";
            try (PreparedStatement ps = conn.prepareStatement(userSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("user_id");
                    String name = rs.getString("name");
                    String email = rs.getString("email");
                    String hash = rs.getString("password_hash");
                    String role = rs.getString("role");
                    boolean active = rs.getBoolean("is_active");

                    User user;
                    if ("CANDIDATE".equalsIgnoreCase(role)) {
                        ArrayList<String> skills = splitCsv(rs.getString("skills_csv"));
                        user = new Candidate(id, name, email, hash, rs.getString("phone"),
                                rs.getString("education"), rs.getDouble("cgpa"),
                                rs.getInt("experience_years"), skills);
                    } else if ("RECRUITER".equalsIgnoreCase(role)) {
                        user = new Recruiter(id, name, email, hash, rs.getString("company_name"),
                                rs.getString("department"), rs.getString("contact_number"));
                    } else {
                        user = new Admin(id, name, email, hash);
                    }
                    user.setActive(active);
                    store.getUsers().add(user);
                }
            }

            // 2. Load Jobs
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM jobs");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Job job = new Job(
                            rs.getString("job_id"),
                            rs.getString("recruiter_id"),
                            rs.getString("title"),
                            rs.getString("company"),
                            rs.getString("description"),
                            splitCsv(rs.getString("required_skills_csv")),
                            rs.getDouble("min_cgpa"),
                            rs.getInt("min_experience"),
                            rs.getString("location")
                    );
                    job.setActive(rs.getBoolean("active"));
                    job.setPostedDate(rs.getString("posted_date"));
                    store.getJobs().add(job);
                }
            }

            // 3. Load Applications
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM applications");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Application app = new Application(
                            rs.getString("application_id"),
                            rs.getString("job_id"),
                            rs.getString("candidate_id")
                    );
                    app.setApplicationDate(rs.getString("application_date"));
                    app.setStatus(ApplicationStatus.valueOf(rs.getString("status")));
                    app.setMatchScore(rs.getDouble("match_score"));
                    app.setCgpaEligible(rs.getBoolean("cgpa_eligible"));
                    app.setRemarks(rs.getString("remarks"));
                    String histRaw = rs.getString("status_history");
                    if (histRaw != null && !histRaw.isEmpty()) {
                        LinkedList<String> hist = new LinkedList<String>();
                        for (String part : histRaw.split(";;")) {
                            if (!part.trim().isEmpty()) hist.add(part);
                        }
                        app.setStatusHistory(hist);
                    }
                    store.getApplications().add(app);
                }
            }

            // 4. Load Interviews
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM interviews");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Interview interview = new Interview(
                            rs.getString("interview_id"),
                            rs.getString("application_id"),
                            rs.getString("candidate_id"),
                            rs.getString("job_id"),
                            rs.getString("recruiter_id"),
                            InterviewRound.valueOf(rs.getString("round")),
                            rs.getString("scheduled_datetime"),
                            rs.getString("mode")
                    );
                    interview.setStatus(InterviewStatus.valueOf(rs.getString("status")));
                    interview.setPerformanceRating(rs.getInt("performance_rating"));
                    interview.setFeedback(rs.getString("feedback"));
                    store.getInterviews().add(interview);
                }
            }

            // 5. Load Preparation Results
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM preparation_results");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PreparationResult pr = new PreparationResult(
                            rs.getString("result_id"),
                            rs.getString("candidate_id"),
                            rs.getString("job_id"),
                            rs.getString("job_title"),
                            PrepRound.valueOf(rs.getString("round")),
                            rs.getInt("total_questions"),
                            rs.getInt("correct_answers"),
                            rs.getInt("marks_obtained"),
                            rs.getInt("max_marks"),
                            rs.getDouble("percentage"),
                            rs.getString("performance_level"),
                            rs.getString("attempt_datetime"),
                            rs.getString("weak_skills")
                    );
                    store.getPreparationResults().add(pr);
                }
            }

            // 6. Load Notifications
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM notifications");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    store.getNotifications().add(new Notification(
                            rs.getString("notification_id"),
                            rs.getString("user_id"),
                            rs.getString("title"),
                            rs.getString("message"),
                            rs.getString("created_at"),
                            rs.getBoolean("is_read")
                    ));
                }
            }

            // 7. Load Login History
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM login_history");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    store.getLoginHistory().add(new LoginRecord(
                            rs.getString("user_id"),
                            rs.getString("user_name"),
                            rs.getString("email"),
                            rs.getString("role"),
                            rs.getString("login_datetime"),
                            rs.getBoolean("success"),
                            rs.getString("status_note")
                    ));
                }
            }

            // 8. Load Favourite Jobs
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM favourite_jobs");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cId = rs.getString("candidate_id");
                    String jId = rs.getString("job_id");
                    store.getFavouriteJobs().computeIfAbsent(cId, k -> new LinkedHashSet<String>()).add(jId);
                }
            }

            return store;
        } catch (SQLException e) {
            throw new DatabaseException("Error loading records from MySQL: " + e.getMessage(), e);
        }
    }

    /**
     * Explicit Delete operation for closing/removing a job record from MySQL (CRUD complete).
     */
    public boolean deleteJobFromDatabase(String jobId) throws DatabaseException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM jobs WHERE job_id = ?")) {
            ps.setString(1, jobId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete job " + jobId + ": " + e.getMessage(), e);
        }
    }

    private ArrayList<String> splitCsv(String csv) {
        ArrayList<String> list = new ArrayList<String>();
        if (csv != null && !csv.trim().isEmpty()) {
            for (String s : csv.split(",")) {
                if (!s.trim().isEmpty()) {
                    list.add(s.trim());
                }
            }
        }
        return list;
    }
}
