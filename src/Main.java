import applications.Application;
import applications.ApplicationManager;
import auth.Admin;
import auth.AuthManager;
import auth.Candidate;
import auth.LoginRecord;
import auth.Recruiter;
import auth.User;
import exceptions.AccountDeactivatedException;
import exceptions.AuthenticationException;
import exceptions.DatabaseException;
import exceptions.DuplicateApplicationException;
import exceptions.DuplicateSlotException;
import exceptions.IneligibleCandidateException;
import exceptions.InvalidInputException;
import exceptions.UserNotFoundException;
import interviews.Interview;
import interviews.InterviewManager;
import interviews.InterviewRound;
import interviews.InterviewStatus;
import jobs.Job;
import jobs.JobManager;
import matching.CandidateMatchResult;
import matching.MatchEngine;
import notifications.Notification;
import notifications.NotificationManager;
import prep.PrepRound;
import prep.PreparationResult;
import prep.QuizManager;
import reports.ReportManager;
import storage.BackupManager;
import storage.CsvManager;
import storage.DataStore;
import storage.DatabaseConfig;
import storage.DatabaseManager;
import storage.FileManager;
import threads.EvaluationTaskQueue;
import threads.InterviewReminderThread;
import threads.MatchingWorkerThread;
import utils.ApplicationStatus;
import utils.ConsoleUI;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;
import java.util.TreeSet;

/**
 * Main Controller for the NEXCRUIT Console Application.
 * Connects Module 1 (Chesta), Module 2 (Himani), Module 3 (Shanaya), and Module 4 (Sanchi)
 * into one unified terminal-based Smart Recruitment & Applicant Tracking System.
 */
public class Main {

    private static Scanner scanner = new Scanner(System.in);

    // Core Managers across all 4 modules
    private static AuthManager authManager;
    private static JobManager jobManager;
    private static ApplicationManager applicationManager;
    private static MatchEngine matchEngine;
    private static InterviewManager interviewManager;
    private static QuizManager quizManager;
    private static NotificationManager notificationManager;
    private static FileManager fileManager;
    private static DatabaseConfig databaseConfig;
    private static DatabaseManager databaseManager;
    private static CsvManager csvManager;
    private static BackupManager backupManager;
    private static ReportManager reportManager;

    private static User currentUser = null;

    public static void main(String[] args) {
        initializeApplication();

        ConsoleUI.printBanner();
        System.out.println(" Welcome to Nexcruit - Smart Recruitment & Applicant Tracking System");

        boolean running = true;
        while (running && hasNextInputLine()) {
            try {
                if (currentUser == null) {
                    running = showMainMenu();
                } else if (currentUser instanceof Candidate) {
                    showCandidateMenu((Candidate) currentUser);
                } else if (currentUser instanceof Recruiter) {
                    showRecruiterMenu((Recruiter) currentUser);
                } else if (currentUser instanceof Admin) {
                    showAdminMenu((Admin) currentUser);
                }
            } catch (Exception e) {
                System.out.println("Notice: " + e.getMessage());
                break;
            }
        }

        saveApplicationState();
        System.out.println("\nThank you for using Nexcruit. Goodbye!");
    }

    private static void initializeApplication() {
        authManager = new AuthManager();
        jobManager = new JobManager();
        applicationManager = new ApplicationManager();
        matchEngine = new MatchEngine();
        interviewManager = new InterviewManager();
        quizManager = new QuizManager();
        notificationManager = new NotificationManager();
        fileManager = new FileManager();
        databaseConfig = new DatabaseConfig();
        databaseManager = new DatabaseManager(databaseConfig);
        csvManager = new CsvManager();
        backupManager = new BackupManager();

        DataStore store = fileManager.loadData();
        fileManager.restoreManagersFromDataStore(store, authManager, jobManager,
                applicationManager, interviewManager, quizManager, notificationManager);

        reportManager = new ReportManager(authManager, jobManager, applicationManager,
                interviewManager, quizManager);
    }

    private static void saveApplicationState() {
        boolean saved = fileManager.saveData(authManager, jobManager, applicationManager,
                interviewManager, quizManager, notificationManager);
        if (saved) {
            ConsoleUI.printInfo("Application state saved successfully to disk.");
        }
    }

    private static boolean hasNextInputLine() {
        return scanner.hasNextLine();
    }

    // =========================================================================
    // MAIN MENU (STEP 4 SPECIFICATION)
    // =========================================================================

    private static boolean showMainMenu() {
        System.out.println();
        System.out.println("====================================================");
        System.out.println("                       NEXCRUIT");
        System.out.println("            SMART RECRUITMENT MANAGEMENT SYSTEM");
        System.out.println("====================================================");
        System.out.println(" 1. Candidate Portal (Register / Login)");
        System.out.println(" 2. Recruiter Portal (Register / Login)");
        System.out.println(" 3. Admin Portal (Admin Login)");
        System.out.println(" 4. Recruitment Reports & Analytics");
        System.out.println(" 5. Notifications & Multithreading Monitor");
        System.out.println(" 6. Database, CSV & Backup Management");
        System.out.println(" 7. Exit");
        System.out.println("====================================================");

        if (!hasNextInputLine()) {
            return false;
        }
        int choice = ConsoleUI.readInt(scanner, "Enter your choice [1-7]: ", 1, 7);
        switch (choice) {
            case 1:
                handlePortalEntry("CANDIDATE");
                break;
            case 2:
                handlePortalEntry("RECRUITER");
                break;
            case 3:
                handleAdminLogin();
                break;
            case 4:
                showReportsMenu();
                break;
            case 5:
                showMultithreadingAndNotificationsMenu();
                break;
            case 6:
                showDatabaseCsvBackupMenu();
                break;
            case 7:
                return false;
        }
        return true;
    }

    // =========================================================================
    // MODULE 1: AUTHENTICATION PORTAL ENTRY (CHESTA)
    // =========================================================================

    private static void handlePortalEntry(String portalRole) {
        ConsoleUI.printHeader(portalRole + " Portal Access");
        System.out.println(" 1. Login to Existing " + portalRole + " Account");
        System.out.println(" 2. Register New " + portalRole + " Account");
        System.out.println(" 3. Back to Main Menu");
        ConsoleUI.printDivider();

        if (!hasNextInputLine()) {
            return;
        }
        int opt = ConsoleUI.readInt(scanner, "Choose option [1-3]: ", 1, 3);
        if (opt == 1) {
            handleRoleLogin(portalRole);
        } else if (opt == 2) {
            if ("CANDIDATE".equalsIgnoreCase(portalRole)) {
                registerCandidateFlow();
            } else {
                registerRecruiterFlow();
            }
        }
    }

    private static void handleAdminLogin() {
        ConsoleUI.printHeader("Administrator Portal Login");
        System.out.println("Default Demo Admin: admin@nexcruit.com / admin123");
        handleRoleLogin("ADMIN");
    }

    private static void handleRoleLogin(String requiredRole) {
        String email = ConsoleUI.readEmail(scanner, "Enter Registered Email: ");
        String password = ConsoleUI.readString(scanner, "Enter Password: ", true);

        try {
            currentUser = authManager.loginWithRole(email, password, requiredRole);
            saveApplicationState();
            ConsoleUI.printSuccess("Welcome, " + currentUser.getName() + " [" + currentUser.getRole() + "]!");
        } catch (AccountDeactivatedException | AuthenticationException | UserNotFoundException | InvalidInputException e) {
            saveApplicationState();
            ConsoleUI.printError(e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void registerCandidateFlow() {
        ConsoleUI.printHeader("Candidate Registration");
        String name = ConsoleUI.readString(scanner, "Enter Full Name: ", true);
        String email = ConsoleUI.readEmail(scanner, "Enter Email Address: ");
        String password = ConsoleUI.readString(scanner, "Enter Password (min 4 chars): ", true);
        String phone = ConsoleUI.readString(scanner, "Enter Phone Number: ", false);
        String education = ConsoleUI.readString(scanner, "Enter Highest Qualification (e.g. B.Tech CS): ", true);
        double cgpa = ConsoleUI.readDouble(scanner, "Enter Cumulative CGPA [0.0 - 10.0]: ", 0.0, 10.0);
        int expYears = ConsoleUI.readInt(scanner, "Enter Years of Experience [0 - 50]: ", 0, 50);

        System.out.print("Enter Technical Skills (comma-separated, e.g. Java, SQL, Git): ");
        String skillsInput = scanner.hasNextLine() ? scanner.nextLine() : "";
        ArrayList<String> skills = parseCommaSeparated(skillsInput);

        try {
            Candidate candidate = authManager.registerCandidate(name, email, password, phone, education, cgpa, expYears, skills);
            saveApplicationState();
            ConsoleUI.printSuccess("Candidate registered! Your ID is: " + candidate.getUserId());
        } catch (InvalidInputException e) {
            ConsoleUI.printError("Registration failed: " + e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void registerRecruiterFlow() {
        ConsoleUI.printHeader("Recruiter Registration");
        String name = ConsoleUI.readString(scanner, "Enter Full Name: ", true);
        String email = ConsoleUI.readEmail(scanner, "Enter Work Email Address: ");
        String password = ConsoleUI.readString(scanner, "Enter Password (min 4 chars): ", true);
        String company = ConsoleUI.readString(scanner, "Enter Company Name: ", true);
        String dept = ConsoleUI.readString(scanner, "Enter Department (e.g. Engineering): ", true);
        String contact = ConsoleUI.readString(scanner, "Enter Contact Phone: ", false);

        try {
            Recruiter recruiter = authManager.registerRecruiter(name, email, password, company, dept, contact);
            saveApplicationState();
            ConsoleUI.printSuccess("Recruiter registered! Your ID is: " + recruiter.getUserId());
        } catch (InvalidInputException e) {
            ConsoleUI.printError("Registration failed: " + e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handlePasswordUpdate(User user) {
        ConsoleUI.printHeader("Update Password [" + user.getUserId() + "]");
        String oldPwd = ConsoleUI.readString(scanner, "Enter Current Password: ", true);
        String newPwd = ConsoleUI.readString(scanner, "Enter New Password (min 6 chars, no spaces): ", true);
        String confirmPwd = ConsoleUI.readString(scanner, "Confirm New Password: ", true);

        if (!newPwd.equals(confirmPwd)) {
            ConsoleUI.printError("New password and confirmation do not match.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        try {
            authManager.updatePassword(user.getUserId(), oldPwd, newPwd);
            saveApplicationState();
            ConsoleUI.printSuccess("Password updated and encrypted securely!");
        } catch (UserNotFoundException | InvalidInputException | AuthenticationException e) {
            ConsoleUI.printError("Password update failed: " + e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    // =========================================================================
    // CANDIDATE PORTAL (MODULES 1, 2 & 3)
    // =========================================================================

    private static void showCandidateMenu(Candidate candidate) {
        int unread = notificationManager.getUnreadCount(candidate.getUserId());
        ConsoleUI.printHeader("Candidate Portal | " + candidate.getName() + " (" + candidate.getUserId() + ")");
        System.out.println("  1. View Profile");
        System.out.println("  2. Update Profile / Change Password");
        System.out.println("  3. Browse Jobs (with Sorting & Pagination)");
        System.out.println("  4. Search and Filter Jobs (Multi-Filter)");
        System.out.println("  5. Favourite Jobs (Save / View / Remove)");
        System.out.println("  6. Apply for Jobs");
        System.out.println("  7. View Applications & Application Timeline");
        System.out.println("  8. Smart Interview Preparation (Shortlisted Jobs)");
        System.out.println("  9. View Preparation Performance & Weak Skills");
        System.out.println(" 10. View Notifications (" + unread + " unread)");
        System.out.println(" 11. Logout");
        ConsoleUI.printDivider();

        if (!hasNextInputLine()) {
            currentUser = null;
            return;
        }
        int choice = ConsoleUI.readInt(scanner, "Enter your choice [1-11]: ", 1, 11);
        switch (choice) {
            case 1:
                candidate.displayProfile();
                ConsoleUI.pressEnterToContinue(scanner);
                break;
            case 2:
                handleCandidateProfileOrPassword(candidate);
                break;
            case 3:
                handleBrowseAndSortJobs(candidate);
                break;
            case 4:
                handleAdvancedJobSearch(candidate);
                break;
            case 5:
                handleFavouriteJobsMenu(candidate);
                break;
            case 6:
                handleCandidateApply(candidate);
                break;
            case 7:
                handleTrackApplications(candidate);
                break;
            case 8:
                handleSmartInterviewPreparation(candidate);
                break;
            case 9:
                handleViewPreparationHistory(candidate);
                break;
            case 10:
                displayUserNotifications(candidate.getUserId());
                break;
            case 11:
                currentUser = null;
                ConsoleUI.printInfo("Logged out successfully.");
                break;
        }
    }

    private static void handleCandidateProfileOrPassword(Candidate candidate) {
        ConsoleUI.printHeader("Profile & Security Settings");
        System.out.println(" 1. Update Profile Details & Skills");
        System.out.println(" 2. Update Account Password");
        System.out.println(" 3. Back");
        int opt = ConsoleUI.readInt(scanner, "Choose [1-3]: ", 1, 3);
        if (opt == 1) {
            String name = ConsoleUI.readString(scanner, "Enter New Name (blank to keep '" + candidate.getName() + "'): ", false);
            if (name.isEmpty()) name = candidate.getName();
            String phone = ConsoleUI.readString(scanner, "Enter New Phone (blank to keep current): ", false);
            if (phone.isEmpty()) phone = candidate.getPhone();
            String edu = ConsoleUI.readString(scanner, "Enter New Education (blank to keep '" + candidate.getEducation() + "'): ", false);
            if (edu.isEmpty()) edu = candidate.getEducation();
            double cgpa = ConsoleUI.readDouble(scanner, "Enter New CGPA [0.0 - 10.0]: ", 0.0, 10.0);
            int exp = ConsoleUI.readInt(scanner, "Enter New Experience [0 - 50]: ", 0, 50);
            System.out.print("Enter New Skills (comma-separated, blank to keep current): ");
            String skillsLine = scanner.hasNextLine() ? scanner.nextLine() : "";
            ArrayList<String> skills = skillsLine.trim().isEmpty() ? candidate.getSkills() : parseCommaSeparated(skillsLine);

            candidate.updateProfile(name, phone, edu, cgpa, exp, skills);
            saveApplicationState();
            ConsoleUI.printSuccess("Candidate profile updated successfully!");
            ConsoleUI.pressEnterToContinue(scanner);
        } else if (opt == 2) {
            handlePasswordUpdate(candidate);
        }
    }

    private static void handleBrowseAndSortJobs(Candidate candidate) {
        ConsoleUI.printHeader("Browse Jobs (Sorting & Stream Pagination)");
        System.out.println(" 1. Sort Alphabetically by Title (Comparable)");
        System.out.println(" 2. Sort by Posted Date (Newest First)");
        System.out.println(" 3. Sort by Minimum CGPA (Lowest First)");
        System.out.println(" 4. View Distinct Skills Required (TreeSet)");
        int opt = ConsoleUI.readInt(scanner, "Choose view [1-4]: ", 1, 4);

        if (opt == 4) {
            TreeSet<String> skills = jobManager.getAllDistinctRequiredSkills();
            System.out.println("Distinct Active Required Skills (Sorted): " + String.join(", ", skills));
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        ArrayList<Job> active = jobManager.getActiveJobs();
        if (active.isEmpty()) {
            System.out.println("No active jobs available.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        ArrayList<Job> sorted = (opt == 1) ? jobManager.sortJobsAlphabetically(active)
                : (opt == 2) ? jobManager.sortJobsByPostedDate(active, true)
                : jobManager.sortJobsByMinCgpa(active, true);

        for (Job j : sorted) {
            j.displaySummary();
        }
        ConsoleUI.printDivider();
        inspectOrApplyJobPrompt(candidate);
    }

    private static void handleAdvancedJobSearch(Candidate candidate) {
        ConsoleUI.printHeader("Advanced Multi-Filter Job Search");
        System.out.println("(Leave any filter blank to skip that criterion)");
        String title = ConsoleUI.readString(scanner, "Job Title Keyword       : ", false);
        String company = ConsoleUI.readString(scanner, "Company Name Keyword    : ", false);
        String location = ConsoleUI.readString(scanner, "Location Keyword        : ", false);
        String skill = ConsoleUI.readString(scanner, "Required Skill Keyword  : ", false);
        String cgpaPrompt = ConsoleUI.readString(scanner, "Filter eligible for your CGPA (" + candidate.getCgpa() + ")? (Y/N): ", false);
        Double maxCgpa = "Y".equalsIgnoreCase(cgpaPrompt) ? candidate.getCgpa() : null;

        ArrayList<Job> matches = jobManager.searchJobs(title, company, location, skill, maxCgpa, true);
        ConsoleUI.printDivider();
        if (matches.isEmpty()) {
            System.out.println("No active jobs matched your filter criteria.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        System.out.println("Found " + matches.size() + " matching job(s):");
        for (Job j : matches) {
            j.displaySummary();
        }
        ConsoleUI.printDivider();
        inspectOrApplyJobPrompt(candidate);
    }

    private static void inspectOrApplyJobPrompt(Candidate candidate) {
        System.out.print("Enter Job ID for details / Apply / Favourite (or press ENTER to return): ");
        String jobId = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (jobId.isEmpty()) return;

        Job job = jobManager.getJobById(jobId);
        if (job == null) {
            ConsoleUI.printError("Job ID not found: " + jobId);
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        job.displayDetails();
        double score = matchEngine.calculateMatchScore(candidate, job);
        boolean eligible = matchEngine.checkCgpaEligibility(candidate, job);
        System.out.printf(" [COMPATIBILITY PREVIEW] Skill Match: %.1f%% | CGPA Eligibility: %s%n",
                score, (eligible ? "ELIGIBLE" : "BELOW CUTOFF"));
        ConsoleUI.printDivider();

        System.out.println(" 1. Apply for this Job");
        System.out.println(" 2. Add to Favourite Jobs");
        System.out.println(" 3. Return");
        int action = ConsoleUI.readInt(scanner, "Choose [1-3]: ", 1, 3);
        if (action == 1) {
            submitApplicationFlow(candidate, job);
        } else if (action == 2) {
            try {
                boolean added = jobManager.addFavouriteJob(candidate.getUserId(), job.getJobId());
                saveApplicationState();
                ConsoleUI.printInfo(added ? "Added " + job.getJobId() + " to Favourites!" : "Job is already in your Favourites.");
            } catch (InvalidInputException e) {
                ConsoleUI.printError(e.getMessage());
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleFavouriteJobsMenu(Candidate candidate) {
        ConsoleUI.printHeader("My Favourite Jobs");
        ArrayList<Job> favs = jobManager.getFavouriteJobs(candidate.getUserId());
        if (favs.isEmpty()) {
            System.out.println("You have no saved favourite jobs yet.");
        } else {
            for (Job j : favs) {
                j.displaySummary();
            }
        }
        ConsoleUI.printDivider();
        System.out.println(" 1. Save a Job to Favourites");
        System.out.println(" 2. Remove a Job from Favourites");
        System.out.println(" 3. Back");
        int opt = ConsoleUI.readInt(scanner, "Choose [1-3]: ", 1, 3);
        if (opt == 1) {
            String jobId = ConsoleUI.readString(scanner, "Enter Job ID to save: ", true);
            try {
                boolean added = jobManager.addFavouriteJob(candidate.getUserId(), jobId);
                saveApplicationState();
                ConsoleUI.printSuccess(added ? "Saved to Favourites!" : "Already saved in your Favourites.");
            } catch (InvalidInputException e) {
                ConsoleUI.printError(e.getMessage());
            }
        } else if (opt == 2) {
            String jobId = ConsoleUI.readString(scanner, "Enter Job ID to remove: ", true);
            boolean removed = jobManager.removeFavouriteJob(candidate.getUserId(), jobId);
            if (removed) {
                saveApplicationState();
                ConsoleUI.printSuccess("Removed from Favourites.");
            } else {
                ConsoleUI.printError("Job not found in your Favourites.");
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleCandidateApply(Candidate candidate) {
        ConsoleUI.printHeader("Apply for a Job Opening");
        ArrayList<Job> activeJobs = jobManager.getActiveJobs();
        if (activeJobs.isEmpty()) {
            System.out.println("No active jobs available.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        for (Job job : activeJobs) {
            boolean applied = applicationManager.hasCandidateApplied(candidate.getUserId(), job.getJobId());
            System.out.printf("[%s] %-26s | Min CGPA: %.2f | %s%n",
                    job.getJobId(), job.getTitle(), job.getMinCgpa(), (applied ? "[APPLIED]" : "[OPEN]"));
        }
        String jobId = ConsoleUI.readString(scanner, "Enter Job ID to apply (or CANCEL): ", true);
        if ("CANCEL".equalsIgnoreCase(jobId)) return;

        Job job = jobManager.getJobById(jobId);
        if (job == null || !job.isActive()) {
            ConsoleUI.printError("Invalid or closed Job ID.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        submitApplicationFlow(candidate, job);
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void submitApplicationFlow(Candidate candidate, Job job) {
        try {
            Application app = applicationManager.applyForJob(candidate.getUserId(), job.getJobId());
            CandidateMatchResult res = matchEngine.evaluateCandidate(candidate, job, app);
            notificationManager.addNotification(job.getRecruiterId(),
                    "New Application (" + app.getApplicationId() + ")",
                    candidate.getName() + " applied for " + job.getTitle() + " (" + res.getMatchPercentage() + "% match).");
            saveApplicationState();
            ConsoleUI.printSuccess("Application submitted! Application ID: " + app.getApplicationId());
            System.out.println(matchEngine.generateSkillWiseBreakdown(res));
        } catch (DuplicateApplicationException | InvalidInputException e) {
            ConsoleUI.printError(e.getMessage());
        }
    }

    private static void handleTrackApplications(Candidate candidate) {
        ConsoleUI.printHeader("My Applications & Timeline");
        ArrayList<Application> apps = applicationManager.getApplicationsByCandidate(candidate.getUserId());
        if (apps.isEmpty()) {
            System.out.println("You have not submitted any applications yet.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        for (Application app : apps) {
            Job job = jobManager.getJobById(app.getJobId());
            String title = (job != null) ? job.getTitle() : app.getJobId();
            System.out.printf("[%s] Job: %-26s | Match: %5.1f%% | Status: %-19s | %s%n",
                    app.getApplicationId(), title, app.getMatchScore(), app.getStatus().name(), app.getRemarks());
        }
        ConsoleUI.printDivider();
        System.out.print("Enter Application ID to view Status Timeline (or press ENTER to continue): ");
        String appId = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (!appId.isEmpty()) {
            Application app = applicationManager.getApplicationById(appId);
            if (app != null && app.getCandidateId().equalsIgnoreCase(candidate.getUserId())) {
                app.displayTimeline();
            } else {
                ConsoleUI.printError("Application not found for your account.");
            }
        }

        ArrayList<Interview> interviews = interviewManager.getInterviewsByCandidate(candidate.getUserId());
        if (!interviews.isEmpty()) {
            ConsoleUI.printHeader("My Scheduled Interviews");
            for (Interview i : interviews) {
                i.displaySummary();
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    // =========================================================================
    // SMART INTERVIEW PREPARATION SYSTEM (MODULE 3 - SHANAYA)
    // =========================================================================

    private static void handleSmartInterviewPreparation(Candidate candidate) {
        ConsoleUI.printHeader("Smart Interview Preparation System (Shortlisted Candidates Only)");

        ArrayList<Application> myApps = applicationManager.getApplicationsByCandidate(candidate.getUserId());
        if (myApps.isEmpty()) {
            System.out.println("You must apply and be shortlisted for a job before accessing Interview Preparation.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        System.out.println("Your Applications Eligibility Status:");
        for (Application a : myApps) {
            Job j = jobManager.getJobById(a.getJobId());
            String accessTag = applicationManager.isCandidateShortlistedForJob(candidate.getUserId(), a.getJobId())
                    ? "[UNLOCKED - SHORTLISTED]"
                    : "[LOCKED - Status: " + a.getStatus().name() + "]";
            System.out.printf("  - Job %-8s (%-25s) -> %s%n",
                    a.getJobId(), (j != null ? j.getTitle() : "Job"), accessTag);
        }
        ConsoleUI.printDivider();

        String jobId = ConsoleUI.readString(scanner, "Enter Job ID for Preparation Quiz (or CANCEL): ", true);
        if ("CANCEL".equalsIgnoreCase(jobId)) return;

        Job job = jobManager.getJobById(jobId);
        if (job == null) {
            ConsoleUI.printError("Job ID not found.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        if (!quizManager.canAccessPreparation(candidate.getUserId(), job.getJobId(), applicationManager)) {
            ConsoleUI.printError("ACCESS DENIED: Only SHORTLISTED candidates for " + job.getJobId()
                    + " can access Smart Interview Preparation.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        System.out.println("\nSelect Interview Preparation Round:");
        PrepRound[] rounds = PrepRound.values();
        for (int i = 0; i < rounds.length; i++) {
            System.out.println(" " + (i + 1) + ". " + rounds[i].getDescription());
        }
        int rChoice = ConsoleUI.readInt(scanner, "Choose round [1-" + rounds.length + "]: ", 1, rounds.length) - 1;

        try {
            quizManager.startInteractivePreparation(candidate, job, rounds[rChoice], applicationManager, scanner);
            saveApplicationState();
        } catch (IneligibleCandidateException | InvalidInputException e) {
            ConsoleUI.printError(e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleViewPreparationHistory(Candidate candidate) {
        ConsoleUI.printHeader("Preparation Performance History | " + candidate.getName());
        ArrayList<PreparationResult> history = quizManager.getResultsByCandidate(candidate.getUserId());
        if (history.isEmpty()) {
            System.out.println("No preparation quizzes taken yet.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        for (PreparationResult pr : history) {
            System.out.printf("[%s] %s | Job: %-8s | Round: %-18s | Score: %d/%d (%.1f%%) | %s%n",
                    pr.getResultId(), pr.getAttemptDateTime(), pr.getJobId(),
                    pr.getRound().name(), pr.getMarksObtained(), pr.getMaxMarks(),
                    pr.getPercentage(), pr.getPerformanceLevel());
        }
        ConsoleUI.printDivider();
        System.out.println("Identified Weak Skills Across Attempts: "
                + (quizManager.getWeakSkillsAcrossAttempts(candidate.getUserId()).isEmpty()
                ? "None" : String.join(", ", quizManager.getWeakSkillsAcrossAttempts(candidate.getUserId()))));
        ConsoleUI.pressEnterToContinue(scanner);
    }

    // =========================================================================
    // RECRUITER PORTAL (MODULES 2, 3 & 4)
    // =========================================================================

    private static void showRecruiterMenu(Recruiter recruiter) {
        int unread = notificationManager.getUnreadCount(recruiter.getUserId());
        int qSize = applicationManager.getQueueSize();

        ConsoleUI.printHeader("Recruiter Portal | " + recruiter.getName() + " [" + recruiter.getCompanyName() + "]");
        System.out.println("  1. Create Job Vacancy");
        System.out.println("  2. Manage Job Vacancies");
        System.out.println("  3. View Applicants & Pending Applications");
        System.out.println("  4. Queue-Based Application Processing (" + qSize + " queued)");
        System.out.println("  5. Evaluate Candidates & Run Background Matching Thread");
        System.out.println("  6. View Rankings, Top 5 Eligible & Skill Breakdown");
        System.out.println("  7. View & Auto-Shortlist Candidates");
        System.out.println("  8. Manage Interviews & Feedback");
        System.out.println("  9. View Recruitment Reports");
        System.out.println(" 10. View Notifications (" + unread + " unread) / Change Password");
        System.out.println(" 11. Logout");
        ConsoleUI.printDivider();

        if (!hasNextInputLine()) {
            currentUser = null;
            return;
        }
        int choice = ConsoleUI.readInt(scanner, "Enter your choice [1-11]: ", 1, 11);
        switch (choice) {
            case 1:
                handleCreateJob(recruiter);
                break;
            case 2:
                handleManageJobs(recruiter);
                break;
            case 3:
                handleViewApplicants(recruiter);
                break;
            case 4:
                handleQueueProcessing();
                break;
            case 5:
                handleEvaluateCandidates(recruiter);
                break;
            case 6:
                handleViewRankingsAndTop5(recruiter);
                break;
            case 7:
                handleViewShortlisted(recruiter);
                break;
            case 8:
                handleInterviewManagementMenu(recruiter);
                break;
            case 9:
                showReportsMenuForRecruiter(recruiter);
                break;
            case 10:
                System.out.println(" 1. View Notifications  2. Update Password");
                int sub = ConsoleUI.readInt(scanner, "Choose [1-2]: ", 1, 2);
                if (sub == 1) displayUserNotifications(recruiter.getUserId());
                else handlePasswordUpdate(recruiter);
                break;
            case 11:
                currentUser = null;
                ConsoleUI.printInfo("Logged out successfully.");
                break;
        }
    }

    private static void handleCreateJob(Recruiter recruiter) {
        ConsoleUI.printHeader("Create New Job Vacancy");
        String title = ConsoleUI.readString(scanner, "Enter Job Title: ", true);
        String desc = ConsoleUI.readString(scanner, "Enter Job Description: ", true);
        System.out.print("Enter Required Skills (comma-separated, e.g. Java, SQL, JDBC, OOP): ");
        String skillsLine = scanner.hasNextLine() ? scanner.nextLine() : "";
        ArrayList<String> skills = parseCommaSeparated(skillsLine);
        if (skills.isEmpty()) {
            ConsoleUI.printError("At least one required skill is required.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        double minCgpa = ConsoleUI.readDouble(scanner, "Enter Minimum CGPA [0.0 - 10.0]: ", 0.0, 10.0);
        int minExp = ConsoleUI.readInt(scanner, "Enter Minimum Experience [0 - 50]: ", 0, 50);
        String loc = ConsoleUI.readString(scanner, "Enter Location (e.g. Bangalore / Remote): ", false);

        try {
            Job job = jobManager.createJob(recruiter.getUserId(), title, recruiter.getCompanyName(),
                    desc, skills, minCgpa, minExp, loc);
            saveApplicationState();
            ConsoleUI.printSuccess("Job published! Job ID: " + job.getJobId());
        } catch (InvalidInputException e) {
            ConsoleUI.printError(e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleManageJobs(Recruiter recruiter) {
        ConsoleUI.printHeader("Manage Job Vacancies");
        ArrayList<Job> myJobs = jobManager.getJobsByRecruiter(recruiter.getUserId());
        if (myJobs.isEmpty()) {
            System.out.println("You have not posted any jobs yet.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        for (Job j : myJobs) {
            j.displaySummary();
        }
        ConsoleUI.printDivider();
        String jobId = ConsoleUI.readString(scanner, "Enter Job ID to manage (or BACK): ", true);
        if ("BACK".equalsIgnoreCase(jobId)) return;

        Job job = jobManager.getJobById(jobId);
        if (job == null || !job.getRecruiterId().equalsIgnoreCase(recruiter.getUserId())) {
            ConsoleUI.printError("Job not found or unauthorized.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        System.out.println(" 1. Edit Job Details  2. Toggle Active/Closed Status  3. Close Job");
        int act = ConsoleUI.readInt(scanner, "Choose [1-3]: ", 1, 3);
        if (act == 1) {
            String title = ConsoleUI.readString(scanner, "New Title (blank to keep '" + job.getTitle() + "'): ", false);
            if (title.isEmpty()) title = job.getTitle();
            String desc = ConsoleUI.readString(scanner, "New Description (blank to keep): ", false);
            if (desc.isEmpty()) desc = job.getDescription();
            double cgpa = ConsoleUI.readDouble(scanner, "New Min CGPA [0-10]: ", 0.0, 10.0);
            int exp = ConsoleUI.readInt(scanner, "New Min Experience [0-50]: ", 0, 50);
            String loc = ConsoleUI.readString(scanner, "New Location (blank to keep): ", false);
            if (loc.isEmpty()) loc = job.getLocation();
            try {
                jobManager.updateJob(job.getJobId(), title, desc, job.getRequiredSkills(), cgpa, exp, loc, job.isActive());
                saveApplicationState();
                ConsoleUI.printSuccess("Job updated successfully.");
            } catch (InvalidInputException e) {
                ConsoleUI.printError(e.getMessage());
            }
        } else if (act == 2) {
            job.setActive(!job.isActive());
            saveApplicationState();
            ConsoleUI.printSuccess("Job status changed to: " + (job.isActive() ? "ACTIVE" : "CLOSED"));
        } else {
            jobManager.deleteJob(job.getJobId());
            saveApplicationState();
            ConsoleUI.printSuccess("Job marked CLOSED.");
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleViewApplicants(Recruiter recruiter) {
        ConsoleUI.printHeader("View Applicants");
        Job job = selectJobForRecruiter(recruiter);
        if (job == null) return;

        ArrayList<Application> apps = applicationManager.getApplicationsByJob(job.getJobId());
        if (apps.isEmpty()) {
            System.out.println("No applications for " + job.getJobId() + ".");
        } else {
            System.out.printf("%-10s | %-10s | %-18s | %-6s | %-8s | %-18s | %s%n",
                    "App ID", "Cand ID", "Candidate Name", "CGPA", "Match %", "Status", "Remarks");
            ConsoleUI.printDivider();
            for (Application a : apps) {
                Candidate c = (Candidate) authManager.getUserById(a.getCandidateId());
                String name = (c != null) ? c.getName() : "Unknown";
                double cgpa = (c != null) ? c.getCgpa() : 0.0;
                System.out.printf("%-10s | %-10s | %-18s | %6.2f | %6.1f%% | %-18s | %s%n",
                        a.getApplicationId(), a.getCandidateId(),
                        name.length() > 18 ? name.substring(0, 15) + "..." : name,
                        cgpa, a.getMatchScore(), a.getStatus().name(), a.getRemarks());
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleQueueProcessing() {
        ConsoleUI.printHeader("FIFO Queue-Based Application Processing");
        ArrayList<Application> queued = applicationManager.getQueuedApplications();
        System.out.println("Current Queue Size: " + queued.size());
        if (queued.isEmpty()) {
            System.out.println("The processing queue is empty.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        for (Application a : queued) {
            a.displaySummary();
        }
        ConsoleUI.printDivider();
        Application peek = applicationManager.peekNextQueuedApplication();
        System.out.println("Next Application in Queue: " + peek);
        System.out.println(" 1. Move Next to UNDER_REVIEW");
        System.out.println(" 2. Move Next to SHORTLISTED");
        System.out.println(" 3. Mark Next as REJECTED");
        System.out.println(" 4. Cancel");
        int opt = ConsoleUI.readInt(scanner, "Action [1-4]: ", 1, 4);
        if (opt == 4) return;

        ApplicationStatus nextStatus = (opt == 1) ? ApplicationStatus.UNDER_REVIEW
                : (opt == 2) ? ApplicationStatus.SHORTLISTED : ApplicationStatus.REJECTED;
        String notes = ConsoleUI.readString(scanner, "Review Remarks: ", false);
        try {
            Application processed = applicationManager.processNextQueuedApplication(nextStatus, notes);
            notificationManager.addNotification(processed.getCandidateId(),
                    "Application Reviewed (" + processed.getApplicationId() + ")",
                    "Your application for " + processed.getJobId() + " moved to: " + nextStatus.name());
            saveApplicationState();
            ConsoleUI.printSuccess("Processed " + processed.getApplicationId() + " -> " + nextStatus.name());
        } catch (InvalidInputException e) {
            ConsoleUI.printError(e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleEvaluateCandidates(Recruiter recruiter) {
        ConsoleUI.printHeader("Evaluate Candidates (MatchEngine + Background Thread)");
        Job job = selectJobForRecruiter(recruiter);
        if (job == null) return;

        ArrayList<Application> apps = applicationManager.getApplicationsByJob(job.getJobId());
        if (apps.isEmpty()) {
            System.out.println("No applications to evaluate for " + job.getJobId() + ".");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        // Run Producer-Consumer multithreaded evaluation
        ArrayList<CandidateMatchResult> results = runBackgroundEvaluation(job, apps);
        for (CandidateMatchResult res : results) {
            System.out.println(matchEngine.generateSkillWiseBreakdown(res));
        }

        saveApplicationState();

        String ans = ConsoleUI.readString(scanner, "\nAuto-shortlist eligible candidates by Match % cutoff? (Y/N): ", false);
        if ("Y".equalsIgnoreCase(ans)) {
            double threshold = ConsoleUI.readDouble(scanner, "Enter Match % cutoff [0.0 - 100.0]: ", 0.0, 100.0);
            ArrayList<CandidateMatchResult> ranked = matchEngine.rankCandidates(results);
            ArrayList<CandidateMatchResult> shortlisted = matchEngine.shortlistCandidates(job, ranked, threshold,
                    applicationManager, notificationManager);
            saveApplicationState();
            ConsoleUI.printSuccess("Shortlisted " + shortlisted.size() + " eligible candidate(s) and notified them!");
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static ArrayList<CandidateMatchResult> runBackgroundEvaluation(Job job, ArrayList<Application> apps) {
        EvaluationTaskQueue queue = new EvaluationTaskQueue(5);
        MatchingWorkerThread worker = new MatchingWorkerThread(queue, matchEngine, notificationManager);
        Thread workerThread = new Thread(worker, "MatchEngine-Worker");
        System.out.println("[Thread State] " + workerThread.getName() + " before start: " + workerThread.getState());
        workerThread.start();
        System.out.println("[Thread State] " + workerThread.getName() + " after start: " + workerThread.getState());

        try {
            for (Application app : apps) {
                User u = authManager.getUserById(app.getCandidateId());
                if (u instanceof Candidate) {
                    queue.produce(new EvaluationTaskQueue.EvaluationTask((Candidate) u, job, app));
                }
            }
            queue.closeQueue();
            workerThread.join();
            System.out.println("[Thread State] " + workerThread.getName() + " completed: " + workerThread.getState()
                    + " (Evaluated " + worker.getProcessedCount() + " applicant(s))");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ConsoleUI.printError("Background evaluation thread interrupted.");
        }
        return worker.getCompletedResults();
    }

    private static void handleViewRankingsAndTop5(Recruiter recruiter) {
        ConsoleUI.printHeader("Candidate Rankings & Top 5 Eligible (PriorityQueue)");
        Job job = selectJobForRecruiter(recruiter);
        if (job == null) return;

        ArrayList<Application> apps = applicationManager.getApplicationsByJob(job.getJobId());
        if (apps.isEmpty()) {
            System.out.println("No applications to rank.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        ArrayList<CandidateMatchResult> results = matchEngine.evaluateJobApplications(job, apps, authManager);
        ArrayList<CandidateMatchResult> top5 = matchEngine.getTopEligibleCandidates(results, 5);
        ArrayList<CandidateMatchResult> allRanked = matchEngine.rankCandidates(results);

        System.out.println("TOP 5 ELIGIBLE CANDIDATES (PriorityQueue Ranked, Strict CGPA Cutoff >= " + job.getMinCgpa() + "):");
        ConsoleUI.printDivider();
        if (top5.isEmpty()) {
            System.out.println("No candidates satisfied the mandatory CGPA requirement.");
        } else {
            int rank = 1;
            for (CandidateMatchResult r : top5) {
                System.out.printf("#%-2d | %-8s | %-18s | Skill: %5.1f%% | Weighted: %5.1f/100 | CGPA: %.2f%n",
                        rank++, r.getCandidate().getUserId(), r.getCandidate().getName(),
                        r.getMatchPercentage(), r.getWeightedScore(), r.getCandidate().getCgpa());
            }
        }

        ConsoleUI.printDivider();
        System.out.println("ALL EVALUATED APPLICANTS BREAKDOWN:");
        for (CandidateMatchResult r : allRanked) {
            System.out.println(r.buildExplanation());
            ConsoleUI.printDivider();
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleViewShortlisted(Recruiter recruiter) {
        ConsoleUI.printHeader("Shortlisted Candidates");
        Job job = selectJobForRecruiter(recruiter);
        if (job == null) return;

        ArrayList<Application> apps = applicationManager.getApplicationsByJob(job.getJobId());
        ArrayList<Application> shortlisted = new ArrayList<Application>();
        for (Application a : apps) {
            if (a.getStatus() == ApplicationStatus.SHORTLISTED
                    || a.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED
                    || a.getStatus() == ApplicationStatus.SELECTED) {
                shortlisted.add(a);
            }
        }
        if (shortlisted.isEmpty()) {
            System.out.println("No shortlisted candidates for " + job.getJobId() + " yet.");
        } else {
            for (Application a : shortlisted) {
                a.displaySummary();
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleInterviewManagementMenu(Recruiter recruiter) {
        boolean inMenu = true;
        while (inMenu) {
            ConsoleUI.printHeader("Interview Management Portal");
            System.out.println(" 1. Schedule Interview (Duplicate Slot Protected)");
            System.out.println(" 2. View Scheduled Interviews");
            System.out.println(" 3. Add Interview Feedback, Rating & Update Outcome");
            System.out.println(" 4. Final Offer / Rejection Decision");
            System.out.println(" 5. Back");
            int ch = ConsoleUI.readInt(scanner, "Choice [1-5]: ", 1, 5);
            switch (ch) {
                case 1:
                    scheduleInterviewFlow(recruiter);
                    break;
                case 2:
                    viewRecruiterInterviews(recruiter);
                    break;
                case 3:
                    updateInterviewOutcomeFlow(recruiter);
                    break;
                case 4:
                    finalDecisionFlow(recruiter);
                    break;
                case 5:
                    inMenu = false;
                    break;
            }
        }
    }

    private static void scheduleInterviewFlow(Recruiter recruiter) {
        String appId = ConsoleUI.readString(scanner, "Enter Shortlisted Application ID: ", true);
        Application app = applicationManager.getApplicationById(appId);
        if (app == null) {
            ConsoleUI.printError("Application not found.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        Job job = jobManager.getJobById(app.getJobId());
        if (job == null || !job.getRecruiterId().equalsIgnoreCase(recruiter.getUserId())) {
            ConsoleUI.printError("Unauthorized access to this application.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        if (!applicationManager.isCandidateShortlistedForJob(app.getCandidateId(), app.getJobId())) {
            ConsoleUI.printError("Only SHORTLISTED candidates can be scheduled for interviews.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        InterviewRound[] rounds = InterviewRound.values();
        for (int i = 0; i < rounds.length; i++) {
            System.out.println(" " + (i + 1) + ". " + rounds[i].getDescription());
        }
        int rIdx = ConsoleUI.readInt(scanner, "Select round [1-" + rounds.length + "]: ", 1, rounds.length) - 1;
        String dateTime = ConsoleUI.readString(scanner, "Enter Date & Time (e.g. 2026-12-20 14:00): ", true);
        String mode = ConsoleUI.readString(scanner, "Enter Mode/Venue (e.g. Google Meet): ", false);

        try {
            Interview interview = interviewManager.scheduleInterview(app.getApplicationId(), app.getCandidateId(),
                    app.getJobId(), recruiter.getUserId(), rounds[rIdx], dateTime, mode);
            applicationManager.updateStatus(app.getApplicationId(), ApplicationStatus.INTERVIEW_SCHEDULED,
                    "Scheduled " + rounds[rIdx].name() + " on " + dateTime);
            notificationManager.addNotification(app.getCandidateId(),
                    "Interview Scheduled (" + interview.getInterviewId() + ")",
                    rounds[rIdx].name() + " for " + job.getTitle() + " on " + dateTime + " (" + interview.getMode() + ")");
            saveApplicationState();
            ConsoleUI.printSuccess("Interview scheduled! ID: " + interview.getInterviewId());
        } catch (DuplicateSlotException | InvalidInputException e) {
            ConsoleUI.printError(e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void viewRecruiterInterviews(Recruiter recruiter) {
        ArrayList<Interview> list = interviewManager.getInterviewsByRecruiter(recruiter.getUserId());
        if (list.isEmpty()) {
            System.out.println("No interviews scheduled yet.");
        } else {
            for (Interview i : list) {
                i.displaySummary();
            }
            System.out.print("Enter Interview ID for full details (or ENTER): ");
            String id = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            if (!id.isEmpty()) {
                Interview found = interviewManager.getInterviewById(id);
                if (found != null) found.displayDetails();
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void updateInterviewOutcomeFlow(Recruiter recruiter) {
        String intId = ConsoleUI.readString(scanner, "Enter Interview ID: ", true);
        Interview interview = interviewManager.getInterviewById(intId);
        if (interview == null || !interview.getRecruiterId().equalsIgnoreCase(recruiter.getUserId())) {
            ConsoleUI.printError("Interview not found or unauthorized.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        interview.displayDetails();
        InterviewStatus[] statuses = InterviewStatus.values();
        for (int i = 0; i < statuses.length; i++) {
            System.out.println(" " + (i + 1) + ". " + statuses[i].getDescription());
        }
        int sIdx = ConsoleUI.readInt(scanner, "Choose Result Status [1-" + statuses.length + "]: ", 1, statuses.length) - 1;
        int rating = ConsoleUI.readInt(scanner, "Enter Performance Rating [1-10]: ", 1, 10);
        String feedback = ConsoleUI.readString(scanner, "Enter Interview Feedback: ", true);

        interviewManager.updateInterviewStatus(interview.getInterviewId(), statuses[sIdx], feedback,
                rating, applicationManager, notificationManager);
        saveApplicationState();
        ConsoleUI.printSuccess("Interview updated and synchronized with Application status!");
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void finalDecisionFlow(Recruiter recruiter) {
        String appId = ConsoleUI.readString(scanner, "Enter Application ID: ", true);
        Application app = applicationManager.getApplicationById(appId);
        if (app == null) {
            ConsoleUI.printError("Application not found.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        System.out.println(" 1. Extend Offer (SELECTED)  2. Reject Candidate (REJECTED)  3. Cancel");
        int ch = ConsoleUI.readInt(scanner, "Choice [1-3]: ", 1, 3);
        if (ch == 1 || ch == 2) {
            ApplicationStatus st = (ch == 1) ? ApplicationStatus.SELECTED : ApplicationStatus.REJECTED;
            String remarks = ConsoleUI.readString(scanner, "Remarks: ", false);
            applicationManager.updateStatus(app.getApplicationId(), st,
                    remarks.isEmpty() ? ("Final decision: " + st.name()) : remarks);
            notificationManager.addNotification(app.getCandidateId(),
                    "Final Application Decision (" + app.getApplicationId() + ")",
                    "Your application status for " + app.getJobId() + " is now: " + st.name());
            saveApplicationState();
            ConsoleUI.printSuccess("Application status updated to " + st.name());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    // =========================================================================
    // ADMIN PORTAL (MODULE 1 - CHESTA & MODULE 4 - SANCHI)
    // =========================================================================

    private static void showAdminMenu(Admin admin) {
        ConsoleUI.printHeader("Admin Portal | " + admin.getName() + " (" + admin.getUserId() + ")");
        System.out.println(" 1. View & Search Users (by Name / Email / Role)");
        System.out.println(" 2. Manage Accounts (Activate / Deactivate)");
        System.out.println(" 3. View Login Activity History");
        System.out.println(" 4. View All Jobs");
        System.out.println(" 5. View All Applications");
        System.out.println(" 6. Recruitment Statistics & Analytics");
        System.out.println(" 7. Update My Password");
        System.out.println(" 8. Logout");
        ConsoleUI.printDivider();

        if (!hasNextInputLine()) {
            currentUser = null;
            return;
        }
        int ch = ConsoleUI.readInt(scanner, "Enter choice [1-8]: ", 1, 8);
        switch (ch) {
            case 1:
                handleAdminSearchUsers();
                break;
            case 2:
                handleAdminAccountActivation();
                break;
            case 3:
                handleAdminViewLoginHistory();
                break;
            case 4:
                for (Job j : jobManager.getAllJobs()) j.displaySummary();
                ConsoleUI.pressEnterToContinue(scanner);
                break;
            case 5:
                for (Application a : applicationManager.getAllApplications()) a.displaySummary();
                ConsoleUI.pressEnterToContinue(scanner);
                break;
            case 6:
                showReportsMenu();
                break;
            case 7:
                handlePasswordUpdate(admin);
                break;
            case 8:
                currentUser = null;
                ConsoleUI.printInfo("Admin logged out successfully.");
                break;
        }
    }

    private static void handleAdminSearchUsers() {
        ConsoleUI.printHeader("Admin User Search & Directory");
        System.out.println(" 1. View All Users (" + authManager.getAllUsers().size() + " total)");
        System.out.println(" 2. Search by Name");
        System.out.println(" 3. Search by Email");
        System.out.println(" 4. Search by Role (CANDIDATE / RECRUITER / ADMIN)");
        int ch = ConsoleUI.readInt(scanner, "Choose [1-4]: ", 1, 4);

        ArrayList<User> list;
        if (ch == 2) {
            list = authManager.searchUsersByName(ConsoleUI.readString(scanner, "Name keyword: ", true));
        } else if (ch == 3) {
            list = authManager.searchUsersByEmail(ConsoleUI.readString(scanner, "Email keyword: ", true));
        } else if (ch == 4) {
            list = authManager.searchUsersByRole(ConsoleUI.readString(scanner, "Role: ", true));
        } else {
            list = authManager.getAllUsers();
        }

        if (list.isEmpty()) {
            System.out.println("No matching users found.");
        } else {
            for (User u : list) {
                System.out.println("  " + u.toString());
            }
            System.out.print("Enter User ID to view full profile (or press ENTER): ");
            String uId = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            if (!uId.isEmpty()) {
                User found = authManager.getUserById(uId);
                if (found != null) found.displayProfile();
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleAdminAccountActivation() {
        ConsoleUI.printHeader("Manage User Account Activation");
        for (User u : authManager.getAllUsers()) {
            System.out.println("  " + u.toString());
        }
        ConsoleUI.printDivider();
        String uId = ConsoleUI.readString(scanner, "Enter User ID to toggle status (or CANCEL): ", true);
        if ("CANCEL".equalsIgnoreCase(uId)) return;

        System.out.println(" 1. Deactivate Account   2. Reactivate Account");
        int ch = ConsoleUI.readInt(scanner, "Choose [1-2]: ", 1, 2);
        boolean ok = (ch == 1) ? authManager.deactivateAccount(uId) : authManager.reactivateAccount(uId);
        if (ok) {
            saveApplicationState();
            ConsoleUI.printSuccess("Account status updated for " + uId.toUpperCase());
        } else {
            ConsoleUI.printError("Operation failed (User ID invalid or protected Admin account).");
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleAdminViewLoginHistory() {
        ConsoleUI.printHeader("System Login Activity Audit Trail");
        ArrayList<LoginRecord> history = authManager.getLoginHistory();
        if (history.isEmpty()) {
            System.out.println("No login activity recorded yet.");
        } else {
            for (LoginRecord r : history) {
                System.out.println("  " + r.toString());
            }
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    // =========================================================================
    // REPORTS, MULTITHREADING & DATABASE/CSV MENUS
    // =========================================================================

    private static void showReportsMenuForRecruiter(Recruiter recruiter) {
        ConsoleUI.printHeader("Recruiter & System Reports");
        System.out.println(" 1. My Recruiter Performance Report");
        System.out.println(" 2. Open Full Analytics Center");
        int ch = ConsoleUI.readInt(scanner, "Choose [1-2]: ", 1, 2);
        if (ch == 1) {
            reportManager.printRecruiterReport(recruiter.getUserId());
            ConsoleUI.pressEnterToContinue(scanner);
        } else {
            showReportsMenu();
        }
    }

    private static void showReportsMenu() {
        boolean inMenu = true;
        while (inMenu) {
            ConsoleUI.printHeader("Nexcruit Analytics & Reports (Module 4 - Sanchi)");
            System.out.println(" 1. Complete Executive Summary");
            System.out.println(" 2. Job-Wise & Most Popular Jobs Report");
            System.out.println(" 3. Skill Demand & Talent Supply Analytics");
            System.out.println(" 4. Interview Pipeline & Success Analytics");
            System.out.println(" 5. Candidate-Wise Complete Report");
            System.out.println(" 6. Recruiter Performance Report");
            System.out.println(" 7. Back");
            int ch = ConsoleUI.readInt(scanner, "Select Report [1-7]: ", 1, 7);
            switch (ch) {
                case 1:
                    reportManager.printExecutiveSummary();
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 2:
                    reportManager.printJobWiseReport();
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 3:
                    reportManager.printSkillAnalytics();
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 4:
                    reportManager.printInterviewAnalytics();
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 5:
                    String cId = ConsoleUI.readString(scanner, "Enter Candidate ID (e.g. CAN-101): ", true);
                    reportManager.printCandidateReport(cId);
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 6:
                    String rId = ConsoleUI.readString(scanner, "Enter Recruiter ID (e.g. REC-101): ", true);
                    reportManager.printRecruiterReport(rId);
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 7:
                    inMenu = false;
                    break;
            }
        }
    }

    private static void showMultithreadingAndNotificationsMenu() {
        boolean inMenu = true;
        while (inMenu) {
            ConsoleUI.printHeader("Notifications & Multithreading Operations");
            System.out.println(" 1. View Notifications for User ID");
            System.out.println(" 2. Run Interview Reminder Background Thread");
            System.out.println(" 3. Display Smart Prep Question Bank Coverage Matrix");
            System.out.println(" 4. Back");
            int ch = ConsoleUI.readInt(scanner, "Choose [1-4]: ", 1, 4);
            switch (ch) {
                case 1:
                    String uId = ConsoleUI.readString(scanner, "Enter User ID (e.g. CAN-101 or REC-101): ", true);
                    displayUserNotifications(uId);
                    break;
                case 2:
                    InterviewReminderThread reminderTask = new InterviewReminderThread(interviewManager, notificationManager);
                    Thread t = new Thread(reminderTask, "Interview-Reminder-Worker");
                    System.out.println("[Thread] State before start: " + t.getState());
                    t.start();
                    try {
                        t.join();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    saveApplicationState();
                    ConsoleUI.printSuccess("Reminder thread finished (" + t.getState() + "). New reminders sent: "
                            + reminderTask.getRemindersGenerated());
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 3:
                    String[][] matrix = quizManager.getQuestionBank().buildQuestionCoverageMatrix();
                    System.out.printf("%-22s | %-10s | %s%n", "Prep Round", "Questions", "Skill Topics Covered");
                    ConsoleUI.printDivider();
                    for (String[] row : matrix) {
                        System.out.printf("%-22s | %-10s | %s%n", row[0], row[1], row[2]);
                    }
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 4:
                    inMenu = false;
                    break;
            }
        }
    }

    private static void displayUserNotifications(String userId) {
        ConsoleUI.printHeader("Notifications Center | " + userId.toUpperCase());
        ArrayList<Notification> list = notificationManager.getNotificationsForUser(userId);
        if (list.isEmpty()) {
            System.out.println("No notifications yet.");
        } else {
            for (Notification n : list) {
                System.out.println("  " + n.toString());
            }
            notificationManager.markAllAsRead(userId);
            saveApplicationState();
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void showDatabaseCsvBackupMenu() {
        boolean inMenu = true;
        while (inMenu) {
            ConsoleUI.printHeader("Database (MySQL/JDBC), CSV & Backup Management");
            System.out.println(" MySQL JDBC Driver Loaded : " + (DatabaseManager.isDriverAvailable() ? "YES" : "NO"));
            System.out.println(" Configured DB URL        : " + databaseConfig.getUrl());
            ConsoleUI.printDivider();
            System.out.println(" 1. Configure MySQL Credentials (Session / Runtime)");
            System.out.println(" 2. Test MySQL Connection & Initialize Schema (12 Tables)");
            System.out.println(" 3. Sync Current Data TO MySQL Database");
            System.out.println(" 4. Load Data FROM MySQL Database");
            System.out.println(" 5. CSV Import (Candidates / Jobs / Applications / Generate Samples)");
            System.out.println(" 6. CSV Export (Candidates / Applications / Interviews / Stats / Prep)");
            System.out.println(" 7. Create Validated System Backup (.nbak)");
            System.out.println(" 8. Recover System Data from Backup (with Validation)");
            System.out.println(" 9. Back");
            ConsoleUI.printDivider();

            int ch = ConsoleUI.readInt(scanner, "Choose [1-9]: ", 1, 9);
            switch (ch) {
                case 1:
                    String url = ConsoleUI.readString(scanner, "DB URL (blank to keep current): ", false);
                    String user = ConsoleUI.readString(scanner, "DB User (blank to keep '" + databaseConfig.getUser() + "'): ", false);
                    String pwd = ConsoleUI.readString(scanner, "DB Password: ", false);
                    databaseConfig.setRuntimeCredentials(url, user, pwd);
                    ConsoleUI.printSuccess("Database credentials updated in session memory.");
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 2:
                    try {
                        databaseManager.testAndInitializeSchema();
                        ConsoleUI.printSuccess("Connected to MySQL and verified all 12 tables!");
                    } catch (DatabaseException e) {
                        ConsoleUI.printError(e.getMessage());
                    }
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 3:
                    try {
                        DataStore store = fileManager.buildDataStore(authManager, jobManager, applicationManager,
                                interviewManager, quizManager, notificationManager);
                        databaseManager.syncDataStoreToDatabase(store);
                        ConsoleUI.printSuccess("All project records synchronized to MySQL database inside a transaction!");
                    } catch (DatabaseException e) {
                        ConsoleUI.printError(e.getMessage());
                    }
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 4:
                    String confirmLoad = ConsoleUI.readString(scanner, "Loading from MySQL replaces current memory state. Proceed? (Y/N): ", true);
                    if ("Y".equalsIgnoreCase(confirmLoad)) {
                        try {
                            DataStore dbStore = databaseManager.loadDataStoreFromDatabase();
                            fileManager.restoreManagersFromDataStore(dbStore, authManager, jobManager,
                                    applicationManager, interviewManager, quizManager, notificationManager);
                            saveApplicationState();
                            ConsoleUI.printSuccess("Data loaded cleanly from MySQL database!");
                        } catch (DatabaseException e) {
                            ConsoleUI.printError(e.getMessage());
                        }
                    }
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 5:
                    handleCsvImportMenu();
                    break;
                case 6:
                    handleCsvExportMenu();
                    break;
                case 7:
                    try {
                        DataStore store = fileManager.buildDataStore(authManager, jobManager, applicationManager,
                                interviewManager, quizManager, notificationManager);
                        File bak = backupManager.createBackup(store);
                        ConsoleUI.printSuccess("Backup created: " + bak.getPath());
                    } catch (IOException | InvalidInputException e) {
                        ConsoleUI.printError("Backup failed: " + e.getMessage());
                    }
                    ConsoleUI.pressEnterToContinue(scanner);
                    break;
                case 8:
                    handleBackupRecoveryMenu();
                    break;
                case 9:
                    inMenu = false;
                    break;
            }
        }
    }

    private static void handleCsvImportMenu() {
        ConsoleUI.printHeader("CSV Import Wizard");
        System.out.println(" 1. Generate Sample CSV Templates in exports/");
        System.out.println(" 2. Import Candidates CSV");
        System.out.println(" 3. Import Jobs CSV");
        System.out.println(" 4. Import Applications CSV");
        int opt = ConsoleUI.readInt(scanner, "Choose [1-4]: ", 1, 4);

        if (opt == 1) {
            try {
                csvManager.createSampleCsvTemplates();
                ConsoleUI.printSuccess("Sample CSVs generated in exports/sample_candidates.csv and exports/sample_jobs.csv");
            } catch (IOException e) {
                ConsoleUI.printError(e.getMessage());
            }
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }

        String path = ConsoleUI.readString(scanner, "Enter CSV file path: ", true);
        CsvManager.ImportResult res = (opt == 2) ? csvManager.importCandidatesFromCsv(path, authManager)
                : (opt == 3) ? csvManager.importJobsFromCsv(path, jobManager)
                : csvManager.importApplicationsFromCsv(path, applicationManager, authManager, jobManager);

        saveApplicationState();
        System.out.println("Import Complete -> Success: " + res.getSuccessCount() + " | Failures: " + res.getFailureCount());
        for (String err : res.getErrorMessages()) {
            System.out.println("  [Row Error] " + err);
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleCsvExportMenu() {
        ConsoleUI.printHeader("CSV Export Center");
        try {
            csvManager.exportCandidatesToCsv("exports/candidates.csv", authManager);
            csvManager.exportJobWiseApplicationsToCsv("exports/job_applications.csv", jobManager, applicationManager, authManager);
            csvManager.exportInterviewsToCsv("exports/interviews.csv", interviewManager);
            csvManager.exportRecruitmentStatsToCsv("exports/recruitment_stats.csv", reportManager);
            csvManager.exportPreparationResultsToCsv("exports/prep_results.csv", quizManager);
            ConsoleUI.printSuccess("All 5 CSV reports exported to exports/ directory!");
        } catch (IOException e) {
            ConsoleUI.printError("Export error: " + e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static void handleBackupRecoveryMenu() {
        ConsoleUI.printHeader("Database Backup Recovery");
        ArrayList<File> backups = backupManager.listAvailableBackups();
        if (backups.isEmpty()) {
            System.out.println("No backup files found in backups/ directory.");
            ConsoleUI.pressEnterToContinue(scanner);
            return;
        }
        for (int i = 0; i < backups.size(); i++) {
            System.out.println(" " + (i + 1) + ". " + backups.get(i).getPath());
        }
        String path = ConsoleUI.readString(scanner, "Enter backup file path to restore: ", true);
        try {
            BackupManager.BackupEnvelope env = backupManager.validateBackupFile(path);
            System.out.printf("Valid Backup Found (Created: %s | Users: %d, Jobs: %d, Apps: %d)%n",
                    env.getCreatedAt(), env.getUserCount(), env.getJobCount(), env.getApplicationCount());
            String confirm = ConsoleUI.readString(scanner, "Confirm overwrite current system state with this backup? (YES/NO): ", true);
            if ("YES".equalsIgnoreCase(confirm)) {
                DataStore recovered = backupManager.recoverFromBackup(path);
                fileManager.restoreManagersFromDataStore(recovered, authManager, jobManager,
                        applicationManager, interviewManager, quizManager, notificationManager);
                saveApplicationState();
                ConsoleUI.printSuccess("System data recovered successfully!");
            } else {
                ConsoleUI.printInfo("Recovery cancelled by user.");
            }
        } catch (InvalidInputException e) {
            ConsoleUI.printError(e.getMessage());
        }
        ConsoleUI.pressEnterToContinue(scanner);
    }

    private static Job selectJobForRecruiter(Recruiter recruiter) {
        ArrayList<Job> myJobs = jobManager.getJobsByRecruiter(recruiter.getUserId());
        if (myJobs.isEmpty()) {
            System.out.println("You have no posted jobs.");
            ConsoleUI.pressEnterToContinue(scanner);
            return null;
        }

        System.out.println("Your Posted Jobs:");
        for (Job j : myJobs) {
            System.out.printf("[%s] %s (%s)%n", j.getJobId(), j.getTitle(), (j.isActive() ? "Active" : "Closed"));
        }
        ConsoleUI.printDivider();

        String jobId = ConsoleUI.readString(scanner, "Enter Job ID: ", true);
        Job job = jobManager.getJobById(jobId);
        if (job == null || !job.getRecruiterId().equalsIgnoreCase(recruiter.getUserId())) {
            ConsoleUI.printError("Invalid Job ID or unauthorized access.");
            ConsoleUI.pressEnterToContinue(scanner);
            return null;
        }
        return job;
    }

    private static ArrayList<String> parseCommaSeparated(String input) {
        ArrayList<String> list = new ArrayList<String>();
        if (input != null && !input.trim().isEmpty()) {
            String[] tokens = input.split(",");
            for (String t : tokens) {
                String trimmed = t.trim();
                if (!trimmed.isEmpty()) {
                    list.add(trimmed);
                }
            }
        }
        return list;
    }
}
