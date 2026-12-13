package test;

import auth.Admin;
import auth.AuthManager;
import auth.Authenticatable;
import auth.Candidate;
import auth.LoginRecord;
import auth.PasswordHasher;
import auth.Recruiter;
import auth.User;
import exceptions.AccountInactiveException;
import exceptions.DuplicateEmailException;
import exceptions.InvalidInputException;
import exceptions.UserNotFoundException;
import storage.DataStore;
import storage.FileManager;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Comprehensive verification suite for Chesta's Authentication & User Management module.
 */
public class AuthModuleTest {

    private static int totalTests = 0;
    private static int passedTests = 0;

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("         NEXCRUIT - CHESTA AUTHENTICATION & USER MANAGEMENT TEST SUITE          ");
        System.out.println("================================================================================");

        testCandidateAndRecruiterRegistration();
        testDuplicateEmailAndInputValidation();
        testPasswordHashingAndUpdates();
        testLoginAllRolesAndAdminLogin();
        testInvalidLoginAttemptsAndHistory();
        testAccountDeactivationAndReactivation();
        testUserSearchAndCounts();
        testLoginHistoryPersistence();

        System.out.println("================================================================================");
        System.out.printf("  TOTAL TESTS: %d | PASSED: %d | FAILED: %d%n",
                totalTests, passedTests, (totalTests - passedTests));
        System.out.println("================================================================================");

        if (passedTests != totalTests) {
            System.exit(1);
        }
    }

    private static void assertTrue(String name, boolean condition) {
        totalTests++;
        if (condition) {
            passedTests++;
            System.out.println("  [PASS] " + name);
        } else {
            System.err.println("  [FAIL] " + name);
        }
    }

    private static void testCandidateAndRecruiterRegistration() {
        System.out.println("\n--- 1. Candidate & Recruiter Registration + Profile Management ---");
        AuthManager auth = new AuthManager();
        try {
            ArrayList<String> skills = new ArrayList<String>();
            skills.add("Java");
            skills.add("java"); // duplicate case-insensitive should normalize cleanly
            skills.add("SQL");

            Candidate cand = auth.registerCandidate("Chesta Verma", "chesta@gmail.com", "chesta12",
                    "+91-9876543210", "B.Tech CSE", 8.9, 1, skills);
            assertTrue("Candidate registered with CAN- prefix", cand.getUserId().startsWith("CAN-"));
            assertTrue("Candidate role is CANDIDATE", "CANDIDATE".equals(cand.getRole()));
            assertTrue("Candidate skills deduplicated case-insensitively", cand.getSkills().size() == 2);
            assertTrue("Candidate active by default", cand.isActive());

            cand.addSkill("Git");
            assertTrue("Candidate addSkill adds new skill", cand.getSkills().size() == 3);
            cand.updateProfile("Chesta V.", "+91-9876543211", "M.Tech CSE", 9.2, 2, cand.getSkills());
            assertTrue("Candidate updateProfile updates CGPA and education",
                    cand.getCgpa() == 9.2 && "M.Tech CSE".equals(cand.getEducation()));

            Recruiter rec = auth.registerRecruiter("Rohan Kapoor", "rohan@tech.com", "rec123",
                    "TechCorp", "Hiring", "9811223344");
            assertTrue("Recruiter registered with REC- prefix", rec.getUserId().startsWith("REC-"));
            assertTrue("Recruiter role is RECRUITER", "RECRUITER".equals(rec.getRole()));
        } catch (Exception e) {
            assertTrue("Unexpected exception in registration: " + e.getMessage(), false);
        }
    }

    private static void testDuplicateEmailAndInputValidation() {
        System.out.println("\n--- 2. Duplicate Email & Input Validation ---");
        AuthManager auth = new AuthManager();
        try {
            auth.registerCandidate("Aarav Jain", "aarav@demo.com", "pass12", 8.0);
        } catch (Exception e) {
            assertTrue("Initial registration succeeded", false);
        }

        boolean caughtDup = false;
        try {
            auth.registerRecruiter("Aarav Two", "AARAV@DEMO.COM", "pass12", "Acme", "HR", "9876543210");
        } catch (DuplicateEmailException e) {
            caughtDup = true;
        } catch (Exception e) {
            caughtDup = false;
        }
        assertTrue("Duplicate email throws DuplicateEmailException", caughtDup);

        boolean caughtBadEmail = false;
        try {
            auth.registerCandidate("Test User", "invalid-email", "pass12", 8.0);
        } catch (InvalidInputException e) {
            caughtBadEmail = true;
        }
        assertTrue("Invalid email throws InvalidInputException", caughtBadEmail);

        boolean caughtEmptyName = false;
        try {
            auth.registerCandidate("   ", "valid@demo.com", "pass12", 8.0);
        } catch (InvalidInputException e) {
            caughtEmptyName = true;
        }
        assertTrue("Empty name throws InvalidInputException", caughtEmptyName);

        boolean caughtBadPhone = false;
        try {
            auth.registerCandidate("Valid Name", "phone@demo.com", "pass12",
                    "not-a-phone", "B.Tech", 8.0, 0, new ArrayList<String>());
        } catch (InvalidInputException e) {
            caughtBadPhone = true;
        }
        assertTrue("Invalid phone throws InvalidInputException", caughtBadPhone);
    }

    private static void testPasswordHashingAndUpdates() {
        System.out.println("\n--- 3. Password Hashing & Update Password ---");
        AuthManager auth = new AuthManager();
        Authenticatable service = auth;

        try {
            Candidate c = auth.registerCandidate("Neha Gupta", "neha@demo.com", "oldPass1", 8.5);
            assertTrue("Password stored as SHA-256 hash", PasswordHasher.isHashed(c.getPassword()));
            assertTrue("Stored hash does not equal plaintext", !"oldPass1".equals(c.getPassword()));
            assertTrue("User.toString never leaks password or hash", !c.toString().contains("oldPass1") && !c.toString().contains("SHA256$"));

            boolean caughtWrongOld = false;
            try {
                service.updatePassword("neha@demo.com", "wrongOld1", "newPass12");
            } catch (InvalidInputException e) {
                caughtWrongOld = true;
            }
            assertTrue("Wrong old password rejected", caughtWrongOld);

            boolean caughtWeakNew = false;
            try {
                service.updatePassword("neha@demo.com", "oldPass1", "weak");
            } catch (InvalidInputException e) {
                caughtWeakNew = true;
            }
            assertTrue("Weak new password rejected", caughtWeakNew);

            boolean updated = service.updatePassword("neha@demo.com", "oldPass1", "newPass12");
            assertTrue("Valid password update succeeds", updated);

            boolean oldBlocked = false;
            try {
                service.login("neha@demo.com", "oldPass1");
            } catch (UserNotFoundException e) {
                oldBlocked = true;
            }
            assertTrue("Old password no longer works after update", oldBlocked);

            User logged = service.login("neha@demo.com", "newPass12");
            assertTrue("New password works for login", logged != null);
        } catch (Exception e) {
            assertTrue("Unexpected exception in password test: " + e.getMessage(), false);
        }
    }

    private static void testLoginAllRolesAndAdminLogin() {
        System.out.println("\n--- 4. Login for All Roles & Dedicated Admin Login ---");
        AuthManager auth = new AuthManager();
        Authenticatable service = auth;

        try {
            auth.registerCandidate("Cand One", "cand@demo.com", "cand123", 8.1);
            auth.registerRecruiter("Rec One", "rec@demo.com", "rec123", "Corp", "Tech", "9876543210");
            auth.registerAdmin("Admin One", "admin@demo.com", "admin123");

            User u1 = service.login("cand@demo.com", "cand123");
            User u2 = service.login("rec@demo.com", "rec123");
            User u3 = service.login("admin@demo.com", "admin123");
            Admin a1 = service.adminLogin("admin@demo.com", "admin123");

            assertTrue("Candidate login succeeds", u1 instanceof Candidate);
            assertTrue("Recruiter login succeeds", u2 instanceof Recruiter);
            assertTrue("Admin login succeeds", u3 instanceof Admin);
            assertTrue("Dedicated adminLogin returns Admin", a1 != null && "ADMIN".equals(a1.getRole()));

            boolean nonAdminBlocked = false;
            try {
                service.adminLogin("cand@demo.com", "cand123");
            } catch (InvalidInputException e) {
                nonAdminBlocked = true;
            }
            assertTrue("Non-admin blocked from dedicated adminLogin", nonAdminBlocked);
        } catch (Exception e) {
            assertTrue("Unexpected exception in role login test: " + e.getMessage(), false);
        }
    }

    private static void testInvalidLoginAttemptsAndHistory() {
        System.out.println("\n--- 5. Invalid Login Attempts & Login History ---");
        AuthManager auth = new AuthManager();
        try {
            auth.registerCandidate("User One", "user1@demo.com", "pass123", 7.8);

            try {
                auth.login("user1@demo.com", "wrong1");
            } catch (UserNotFoundException ignored) {
            }
            try {
                auth.login("unknown@demo.com", "pass123");
            } catch (UserNotFoundException ignored) {
            }
            assertTrue("Failed login count tracked for user1@demo.com", auth.getFailedLoginAttempts("user1@demo.com") == 1);

            auth.login("user1@demo.com", "pass123");
            assertTrue("Failed login count resets after successful login", auth.getFailedLoginAttempts("user1@demo.com") == 0);

            ArrayList<LoginRecord> history = auth.getLoginHistory();
            assertTrue("Login history recorded 3 attempts", history.size() == 3);
            String report = auth.buildLoginHistoryReport();
            assertTrue("Login history report contains username and role, never password",
                    report.contains("user1@demo.com") && report.contains("CANDIDATE") && !report.contains("pass123"));
        } catch (Exception e) {
            assertTrue("Unexpected exception in login history test: " + e.getMessage(), false);
        }
    }

    private static void testAccountDeactivationAndReactivation() {
        System.out.println("\n--- 6. Account Deactivation & Reactivation ---");
        AuthManager auth = new AuthManager();
        try {
            Admin admin = auth.registerAdmin("Admin", "adm@demo.com", "admin123");
            Candidate cand = auth.registerCandidate("Target User", "target@demo.com", "pass123", 8.0);

            boolean selfBlock = false;
            try {
                auth.deactivateUser(admin.getUserId(), admin.getUserId());
            } catch (InvalidInputException e) {
                selfBlock = true;
            }
            assertTrue("Admin cannot deactivate own account", selfBlock);

            auth.deactivateUser(cand.getUserId(), admin.getUserId());
            assertTrue("Candidate status is inactive", !cand.isActive());

            boolean blockedLogin = false;
            try {
                auth.login("target@demo.com", "pass123");
            } catch (AccountInactiveException e) {
                blockedLogin = true;
            }
            assertTrue("Deactivated user prevented from logging in with AccountInactiveException", blockedLogin);

            auth.reactivateUser(cand.getEmail());
            assertTrue("Candidate reactivated", cand.isActive());

            User reactivatedLogin = auth.login("target@demo.com", "pass123");
            assertTrue("Reactivated user can log in again", reactivatedLogin != null);
        } catch (Exception e) {
            assertTrue("Unexpected exception in deactivation test: " + e.getMessage(), false);
        }
    }

    private static void testUserSearchAndCounts() {
        System.out.println("\n--- 7. User Search & Total User Counts ---");
        AuthManager auth = new AuthManager();
        try {
            auth.registerCandidate("Alice Ray", "alice@mail.com", "pass123", 8.5);
            auth.registerRecruiter("Bob Singh", "bob@corp.com", "pass123", "Corp", "HR", "9876543210");
            auth.registerAdmin("Super Admin", "super@nexcruit.com", "admin123");

            assertTrue("Total registered users is 3", auth.getTotalUserCount() == 3);
            assertTrue("Search by name finds Alice", auth.searchUsersByName("alice").size() == 1);
            assertTrue("Search by email finds Bob", auth.searchUsersByEmail("corp.com").size() == 1);
            assertTrue("Search by role RECRUITER finds 1", auth.searchUsersByRole("RECRUITER").size() == 1);

            HashMap<String, Integer> counts = auth.getUserRoleCounts();
            assertTrue("Role count map tracks 1 candidate, 1 recruiter, 1 admin",
                    counts.get("CANDIDATE") == 1 && counts.get("RECRUITER") == 1 && counts.get("ADMIN") == 1);
        } catch (Exception e) {
            assertTrue("Unexpected exception in search test: " + e.getMessage(), false);
        }
    }

    private static void testLoginHistoryPersistence() {
        System.out.println("\n--- 8. DataStore Login History Persistence ---");
        AuthManager auth = new AuthManager();
        try {
            auth.registerCandidate("Persist User", "persist2@demo.com", "pass123", 8.0);
            auth.login("persist2@demo.com", "pass123");

            DataStore store = new DataStore();
            store.setUsers(auth.getAllUsers());
            store.setLoginHistory(auth.getLoginHistory());

            AuthManager restored = new AuthManager();
            restored.restoreUsers(store.getUsers());
            restored.restoreLoginHistory(store.getLoginHistory());

            assertTrue("Restored auth has 1 user", restored.getTotalUserCount() == 1);
            assertTrue("Restored auth has 1 login record", restored.getLoginHistory().size() == 1);
            assertTrue("Restored user can still verify hashed password",
                    restored.login("persist2@demo.com", "pass123") != null);

            // Also ensure FileManager seed data creates valid hashed accounts
            FileManager fm = new FileManager();
            DataStore seed = fm.createInitialSeedData();
            AuthManager seedAuth = new AuthManager();
            seedAuth.restoreUsers(seed.getUsers());
            assertTrue("Seed admin account logs in via adminLogin",
                    seedAuth.adminLogin("admin@nexcruit.com", "admin123") != null);
        } catch (Exception e) {
            assertTrue("Unexpected exception in persistence test: " + e.getMessage(), false);
        }
    }
}
