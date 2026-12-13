package test;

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
import exceptions.DuplicateApplicationException;
import exceptions.DuplicateSlotException;
import exceptions.IneligibleCandidateException;
import exceptions.InvalidInputException;
import interviews.Interview;
import interviews.InterviewManager;
import interviews.InterviewRound;
import interviews.InterviewStatus;
import jobs.Job;
import jobs.JobManager;
import matching.CandidateMatchResult;
import matching.MatchEngine;
import notifications.NotificationManager;
import prep.PrepRound;
import prep.PreparationResult;
import prep.Question;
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
import utils.PasswordHasher;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Comprehensive verification suite for all upgraded features across Modules 1-4.
 */
public class FinalUpgradeVerificationSuite {

    private static int total = 0;
    private static int passed = 0;

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("      NEXCRUIT FINAL UPGRADE - COMPREHENSIVE VERIFICATION TEST SUITE            ");
        System.out.println("================================================================================");

        testModule1AuthUpgrades();
        testModule2JobAndApplicationUpgrades();
        testModule3MatchingAndSmartPrepUpgrades();
        testModule3MultithreadingAndInterviews();
        testModule4CsvBackupSerializationAndAnalytics();

        System.out.println("\n================================================================================");
        System.out.printf(" TOTAL VERIFICATION CHECKS: %d | PASSED: %d | FAILED: %d%n", total, passed, (total - passed));
        System.out.println("================================================================================");
        if (passed != total) {
            System.exit(1);
        }
    }

    private static void check(String label, boolean condition) {
        total++;
        if (condition) {
            passed++;
            System.out.println("  [PASS] " + label);
        } else {
            System.err.println("  [FAIL] " + label);
        }
    }

    private static void testModule1AuthUpgrades() {
        System.out.println("\n--- MODULE 1: Authentication, Hashing, Deactivation & Login Activity ---");
        AuthManager auth = new AuthManager();
        try {
            Admin admin = auth.registerAdmin("Root Admin", "admin@nexcruit.com", "admin123");
            Candidate c = auth.registerCandidate("Kavya Nair", "kavya@gmail.com", "pass123",
                    "9876543210", "B.Tech CSE", 8.9, 1, new ArrayList<String>(Arrays.asList("Java", "SQL", "OOP")));
            Recruiter r = auth.registerRecruiter("Rohan Malhotra", "rohan@tcs.com", "rec123",
                    "TCS", "Campus Hiring", "9988776655");

            // Password hashing check
            check("Password stored as 64-char SHA-256 hash", PasswordHasher.isHashed(c.getPassword()));
            check("Password never shown in toString()", !c.toString().contains("pass123") && !c.toString().contains(c.getPassword()));

            // Admin login + Role check
            User loggedAdmin = auth.loginWithRole("admin@nexcruit.com", "admin123", "ADMIN");
            check("Admin portal login succeeds", loggedAdmin instanceof Admin);

            // Search users by name, email, role
            check("Search user by name", auth.searchUsersByName("Kavya").size() == 1);
            check("Search user by email", auth.searchUsersByEmail("rohan@tcs.com").size() == 1);
            check("Search users by role", auth.searchUsersByRole("RECRUITER").size() == 1);

            // Password update validation + hashing
            boolean caughtWrongOld = false;
            try {
                auth.updatePassword(c.getUserId(), "wrongOld", "newpass123");
            } catch (AuthenticationException e) {
                caughtWrongOld = true;
            }
            check("Incorrect old password rejected", caughtWrongOld);

            auth.updatePassword(c.getUserId(), "pass123", "newSecure99");
            User loggedCand = auth.login("kavya@gmail.com", "newSecure99");
            check("Login works after password update", loggedCand.getUserId().equals(c.getUserId()));

            // Account deactivation & reactivation
            auth.deactivateAccount(c.getUserId());
            boolean blockedDeactivated = false;
            try {
                auth.login("kavya@gmail.com", "newSecure99");
            } catch (AccountDeactivatedException e) {
                blockedDeactivated = true;
            }
            check("Deactivated account blocked from login", blockedDeactivated);

            auth.reactivateAccount(c.getUserId());
            check("Reactivated account allowed to log in", auth.login("kavya@gmail.com", "newSecure99") != null);

            // Login history tracking
            ArrayList<LoginRecord> hist = auth.getLoginHistory();
            check("Login history recorded attempts (success & blocked)", hist.size() >= 4);
        } catch (Exception e) {
            check("Module 1 unexpected error: " + e.getMessage(), false);
        }
    }

    private static void testModule2JobAndApplicationUpgrades() {
        System.out.println("\n--- MODULE 2: Advanced Search, Sorting, Favourites & Queue Processing ---");
        JobManager jm = new JobManager();
        ApplicationManager am = new ApplicationManager();
        try {
            Job j1 = jm.createJob("REC-101", "Zeta Backend Dev", "Infosys", "Java APIs",
                    new ArrayList<String>(Arrays.asList("Java", "Spring Boot", "SQL")), 7.5, 1, "Bangalore");
            Job j2 = jm.createJob("REC-101", "Alpha Cloud Engineer", "Google", "Cloud Systems",
                    new ArrayList<String>(Arrays.asList("Java", "Docker", "SQL")), 8.5, 2, "Hyderabad");
            Job j3 = jm.createJob("REC-101", "Data Analyst", "Wipro", "SQL Analytics",
                    new ArrayList<String>(Arrays.asList("SQL", "Python")), 6.5, 0, "Bangalore");

            // Multi-filter search
            ArrayList<Job> filtered = jm.searchJobs("", "", "Bangalore", "SQL", 7.8, true);
            check("Multi-filter job search returns matching jobs", filtered.size() == 2);

            // Sorting (Comparable + Comparator)
            ArrayList<Job> alpha = jm.sortJobsAlphabetically(null);
            check("Comparable alphabetical sorting puts Alpha first", alpha.get(0).getJobId().equals(j2.getJobId()));
            ArrayList<Job> byCgpa = jm.sortJobsByMinCgpa(null, true);
            check("Comparator sorting by minCGPA ascending puts 6.5 first", byCgpa.get(0).getJobId().equals(j3.getJobId()));

            // TreeSet + Pagination
            check("Distinct skills TreeSet extracted", jm.getAllDistinctRequiredSkills().contains("Docker"));
            check("Stream pagination limit works", jm.getJobsPage(1, 2).size() == 2);

            // Favourite jobs
            check("Add favourite job succeeds", jm.addFavouriteJob("CAN-101", j1.getJobId()));
            check("Duplicate favourite prevented", !jm.addFavouriteJob("CAN-101", j1.getJobId()));
            check("Remove favourite job works", jm.removeFavouriteJob("CAN-101", j1.getJobId()));

            // Application FIFO queue + Timeline
            Application a1 = am.applyForJob("CAN-101", j1.getJobId());
            Application a2 = am.applyForJob("CAN-102", j2.getJobId());
            check("Queue has 2 applications after submission", am.getQueueSize() == 2);

            Application processed = am.processNextQueuedApplication(ApplicationStatus.UNDER_REVIEW, "Screened by HR");
            check("FIFO queue processes oldest application first", processed.getApplicationId().equals(a1.getApplicationId()));
            check("Application timeline tracks multiple stages", processed.getStatusHistory().size() >= 2);
            check("Queue decremented after processing", am.getQueueSize() == 1);

            boolean duplicateBlocked = false;
            try {
                am.applyForJob("CAN-101", j1.getJobId());
            } catch (DuplicateApplicationException e) {
                duplicateBlocked = true;
            }
            check("Duplicate application blocked cleanly", duplicateBlocked);
        } catch (Exception e) {
            check("Module 2 unexpected error: " + e.getMessage(), false);
        }
    }

    private static void testModule3MatchingAndSmartPrepUpgrades() {
        System.out.println("\n--- MODULE 3: PriorityQueue Top-5 Ranking & Smart Interview Preparation ---");
        MatchEngine engine = new MatchEngine();
        ApplicationManager am = new ApplicationManager();
        QuizManager qm = new QuizManager();

        try {
            Job job = new Job("JOB-101", "REC-101", "Java Developer", "TechCorp", "Backend",
                    new ArrayList<String>(Arrays.asList("Java", "OOP", "SQL", "JDBC")), 7.5, 1, "Remote");

            Candidate cand1 = new Candidate("CAN-101", "Top Candidate", "c1@test.com", "pass123", "1", "B.Tech CS", 9.0, 2,
                    new ArrayList<String>(Arrays.asList("Java", "OOP", "SQL", "JDBC")));
            Candidate cand2 = new Candidate("CAN-102", "Ineligible High Skill", "c2@test.com", "pass123", "2", "B.Tech CS", 6.2, 3,
                    new ArrayList<String>(Arrays.asList("Java", "OOP", "SQL", "JDBC")));
            Candidate cand3 = new Candidate("CAN-103", "Mid Candidate", "c3@test.com", "pass123", "3", "B.Tech CS", 8.2, 1,
                    new ArrayList<String>(Arrays.asList("Java", "OOP")));

            Application app1 = am.applyForJob(cand1.getUserId(), job.getJobId());
            Application app2 = am.applyForJob(cand2.getUserId(), job.getJobId());
            Application app3 = am.applyForJob(cand3.getUserId(), job.getJobId());

            ArrayList<CandidateMatchResult> evals = new ArrayList<CandidateMatchResult>();
            evals.add(engine.evaluateCandidate(cand2, job, app2));
            evals.add(engine.evaluateCandidate(cand3, job, app3));
            evals.add(engine.evaluateCandidate(cand1, job, app1));

            ArrayList<CandidateMatchResult> top5 = engine.getTopEligibleCandidates(evals, 5);
            check("PriorityQueue Top-5 excludes CGPA-ineligible candidate", top5.size() == 2);
            check("Top #1 ranked candidate is CAN-101", top5.get(0).getCandidate().getUserId().equals("CAN-101"));
            check("Weighted explanation built cleanly", top5.get(0).buildExplanation().contains("Weighted Breakdown"));

            // Shortlist CAN-101 only; keep CAN-103 as APPLIED
            engine.shortlistCandidates(job, engine.rankCandidates(evals), 80.0, am);

            // Smart Interview Prep Access Control
            check("Shortlisted CAN-101 granted prep access", qm.canAccessPreparation("CAN-101", "JOB-101", am));
            check("Non-shortlisted CAN-103 denied prep access", !qm.canAccessPreparation("CAN-103", "JOB-101", am));

            boolean blockedNonShortlisted = false;
            try {
                ArrayList<Question> qs = qm.getQuestionBank().getQuestionsForJobAndRound(job, PrepRound.DATABASE_SQL_ROUND, 3);
                qm.recordEvaluatedQuiz(cand3, job, PrepRound.DATABASE_SQL_ROUND, am, qs, Arrays.asList(1, 1, 1));
            } catch (IneligibleCandidateException e) {
                blockedNonShortlisted = true;
            }
            check("QuizManager throws IneligibleCandidateException for unshortlisted applicant", blockedNonShortlisted);

            // Run quiz evaluation & check weak-skill analytics + history persistence
            ArrayList<Question> sqlQs = qm.getQuestionBank().getQuestionsForJobAndRound(job, PrepRound.DATABASE_SQL_ROUND, 3);
            List<Integer> wrongAnswers = Arrays.asList(4, 4, 4); // deliberately miss to verify weak skill detection
            PreparationResult prepRes = qm.recordEvaluatedQuiz(cand1, job, PrepRound.DATABASE_SQL_ROUND, am, sqlQs, wrongAnswers);
            check("Quiz history saved for CAN-101", qm.getResultsByCandidate("CAN-101").size() == 1);
            check("Weak skills detected accurately", !prepRes.getWeakSkills().isEmpty());
            check("Multidimensional question coverage matrix built", qm.getQuestionBank().buildQuestionCoverageMatrix().length == 4);
        } catch (Exception e) {
            check("Module 3 matching/prep unexpected error: " + e.getMessage(), false);
        }
    }

    private static void testModule3MultithreadingAndInterviews() {
        System.out.println("\n--- MODULE 3: Multithreading (Producer-Consumer) & Duplicate Slot Protection ---");
        InterviewManager im = new InterviewManager();
        ApplicationManager am = new ApplicationManager();
        NotificationManager nm = new NotificationManager();
        MatchEngine engine = new MatchEngine();

        try {
            Application app = am.applyForJob("CAN-101", "JOB-101");
            am.updateStatus(app.getApplicationId(), ApplicationStatus.SHORTLISTED, "Shortlisted");

            Interview int1 = im.scheduleInterview(app.getApplicationId(), "CAN-101", "JOB-101", "REC-101",
                    InterviewRound.TECHNICAL_ROUND_1, "2026-12-22 10:00", "Google Meet");

            // Duplicate slot check
            boolean dupSlotBlocked = false;
            try {
                im.scheduleInterview("APP-999", "CAN-101", "JOB-102", "REC-101",
                        InterviewRound.HR_ROUND, "2026-12-22 10:00", "Zoom");
            } catch (DuplicateSlotException e) {
                dupSlotBlocked = true;
            }
            check("Duplicate interview slot prevented with DuplicateSlotException", dupSlotBlocked);

            // Sync interview status -> FAILED updates ApplicationStatus to REJECTED
            im.updateInterviewStatus(int1.getInterviewId(), InterviewStatus.FAILED, "Weak system design", 4, am, nm);
            check("Failed interview automatically updates ApplicationStatus to REJECTED",
                    am.getApplicationById(app.getApplicationId()).getStatus() == ApplicationStatus.REJECTED);
            check("Candidate received notification on interview update", nm.getUnreadCount("CAN-101") >= 1);

            // Producer-Consumer Multithreading test
            Job job = new Job("JOB-201", "REC-101", "Backend Dev", "TCS", "Java",
                    new ArrayList<String>(Arrays.asList("Java", "SQL")), 7.0, 0, "Pune");
            Candidate c = new Candidate("CAN-201", "Thread Tester", "t@t.com", "pass123", "1", "B.Tech", 8.5, 1,
                    new ArrayList<String>(Arrays.asList("Java", "SQL")));
            Application appThread = am.applyForJob("CAN-201", "JOB-201");

            EvaluationTaskQueue queue = new EvaluationTaskQueue(4);
            MatchingWorkerThread worker = new MatchingWorkerThread(queue, engine, nm);
            Thread t = new Thread(worker, "Test-Match-Worker");
            check("Thread starts in NEW state", t.getState() == Thread.State.NEW);
            t.start();
            queue.produce(new EvaluationTaskQueue.EvaluationTask(c, job, appThread));
            queue.closeQueue();
            t.join();
            check("Producer-Consumer thread evaluated candidate cleanly",
                    worker.getProcessedCount() == 1 && t.getState() == Thread.State.TERMINATED);

            // Interview Reminder Background Thread
            im.scheduleInterview(app.getApplicationId(), "CAN-301", "JOB-201", "REC-101",
                    InterviewRound.HR_ROUND, "2026-12-29 11:00", "Zoom");
            InterviewReminderThread remWorker = new InterviewReminderThread(im, nm);
            Thread remThread = new Thread(remWorker, "Test-Reminder-Worker");
            remThread.start();
            remThread.join();
            check("InterviewReminderThread delivered reminder notification", remWorker.getRemindersGenerated() == 1);
        } catch (Exception e) {
            check("Module 3 threading/interview unexpected error: " + e.getMessage(), false);
        }
    }

    private static void testModule4CsvBackupSerializationAndAnalytics() {
        System.out.println("\n--- MODULE 4: CSV Import/Export, Backup/Recovery, JDBC Readiness & Analytics ---");
        AuthManager auth = new AuthManager();
        JobManager jm = new JobManager();
        ApplicationManager am = new ApplicationManager();
        InterviewManager im = new InterviewManager();
        QuizManager qm = new QuizManager();
        NotificationManager nm = new NotificationManager();
        FileManager fm = new FileManager();
        CsvManager csv = new CsvManager();
        BackupManager bm = new BackupManager();
        ReportManager rm = new ReportManager(auth, jm, am, im, qm);

        try {
            auth.registerRecruiter("HR Rec", "hr@corp.com", "pass123", "Corp", "Tech", "999");
            csv.createSampleCsvTemplates();
            CsvManager.ImportResult candImp = csv.importCandidatesFromCsv("exports/sample_candidates.csv", auth);
            CsvManager.ImportResult jobImp = csv.importJobsFromCsv("exports/sample_jobs.csv", jm);
            check("CSV candidate import succeeded (2 rows)", candImp.getSuccessCount() == 2 && candImp.getFailureCount() == 0);
            check("CSV job import succeeded (1 row)", jobImp.getSuccessCount() == 1);

            // Duplicate CSV import test
            CsvManager.ImportResult dupImp = csv.importCandidatesFromCsv("exports/sample_candidates.csv", auth);
            check("Duplicate CSV import rows caught gracefully", dupImp.getFailureCount() == 2);

            // Export CSVs & byte stream copy
            boolean exp1 = csv.exportCandidatesToCsv("exports/test_candidates.csv", auth);
            boolean exp2 = csv.exportRecruitmentStatsToCsv("exports/test_stats.csv", rm);
            boolean exp3 = csv.copyFileByteStream("exports/test_stats.csv", "exports/test_stats_copy.csv");
            check("CSV export and FileInputStream/FileOutputStream copy work", exp1 && exp2 && exp3);

            // Backup & Recovery validation
            DataStore snap = fm.buildDataStore(auth, jm, am, im, qm, nm);
            File bakFile = bm.createBackup(snap);
            BackupManager.BackupEnvelope env = bm.validateBackupFile(bakFile.getPath());
            DataStore restored = bm.recoverFromBackup(bakFile.getPath());
            check("Backup creation, validation, and recovery succeed",
                    env.getUserCount() == 3 && restored.getJobs().size() == 1);

            // Analytics methods
            check("ReportManager executive summary rows generated", rm.buildSummaryRows().size() >= 10);
            rm.printSkillAnalytics();
            rm.printInterviewAnalytics();
            rm.printCandidateReport(auth.getCandidates().get(0).getUserId());

            // JDBC Driver & Config check (never exposes password)
            DatabaseConfig dbCfg = new DatabaseConfig();
            DatabaseManager dbMgr = new DatabaseManager(dbCfg);
            check("MySQL JDBC driver com.mysql.cj.jdbc.Driver loaded", DatabaseManager.isDriverAvailable());
            check("DatabaseConfig returns server URL cleanly", dbMgr.getConfig().getServerBaseUrl().contains("jdbc:mysql://"));
        } catch (Exception e) {
            check("Module 4 unexpected error: " + e.getMessage(), false);
        }
    }
}
