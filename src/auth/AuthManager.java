package auth;

import exceptions.AccountDeactivatedException;
import exceptions.AuthenticationException;
import exceptions.InvalidInputException;
import exceptions.UserNotFoundException;
import utils.GenericRepository;
import utils.InputValidator;
import utils.PasswordHasher;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Manages user accounts, registrations, logins, password updates, activation, and login activity.
 * Module 1 Owner: Chesta
 *
 * Concepts used:
 * - HashMap & HashSet (O(1) lookups and duplicate email prevention)
 * - ArrayList (collections of users and login records)
 * - Custom Exceptions (InvalidInputException, UserNotFoundException, AccountDeactivatedException, AuthenticationException)
 * - Generics & Lambdas via GenericRepository
 * - Password Hashing (SHA-256)
 */
public class AuthManager implements Authenticatable, Serializable {
    private static final long serialVersionUID = 1L;

    // Fast lookup maps
    private HashMap<String, User> usersByEmail;
    private HashMap<String, User> usersById;
    private HashSet<String> registeredEmails;
    private ArrayList<LoginRecord> loginHistory;

    // Simple counters to auto-generate unique user IDs
    private int candidateCounter;
    private int recruiterCounter;
    private int adminCounter;

    public AuthManager() {
        this.usersByEmail = new HashMap<String, User>();
        this.usersById = new HashMap<String, User>();
        this.registeredEmails = new HashSet<String>();
        this.loginHistory = new ArrayList<LoginRecord>();
        this.candidateCounter = 101;
        this.recruiterCounter = 101;
        this.adminCounter = 101;
    }

    private void ensureCollectionsInitialized() {
        if (registeredEmails == null) {
            registeredEmails = new HashSet<String>(usersByEmail.keySet());
        }
        if (loginHistory == null) {
            loginHistory = new ArrayList<LoginRecord>();
        }
    }

    private void validateCommon(String name, String email, String password) throws InvalidInputException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(name)) {
            throw new InvalidInputException("Name cannot be empty.");
        }
        if (!InputValidator.isValidEmail(email)) {
            throw new InvalidInputException("Invalid email format provided: " + email);
        }
        if (!InputValidator.isValidPassword(password)) {
            throw new InvalidInputException("Password must be at least 4 characters long.");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (registeredEmails.contains(cleanEmail) || usersByEmail.containsKey(cleanEmail)) {
            throw new InvalidInputException("An account with email " + email + " already exists.");
        }
    }

    private void saveUser(User user) {
        ensureCollectionsInitialized();
        String emailKey = user.getEmail().toLowerCase();
        usersByEmail.put(emailKey, user);
        usersById.put(user.getUserId(), user);
        registeredEmails.add(emailKey);
    }

    public Candidate registerCandidate(String name, String email, String password,
                                       String phone, String education, double cgpa,
                                       int experienceYears, ArrayList<String> skills)
            throws InvalidInputException {

        validateCommon(name, email, password);

        if (!InputValidator.isValidCgpa(cgpa)) {
            throw new InvalidInputException("CGPA must be between 0.0 and 10.0.");
        }
        if (!InputValidator.isValidExperience(experienceYears)) {
            throw new InvalidInputException("Experience must be between 0 and 50 years.");
        }

        String userId = "CAN-" + candidateCounter++;
        Candidate candidate = new Candidate(userId, name.trim(), email.trim().toLowerCase(),
                password, phone, education, cgpa, experienceYears, skills);

        saveUser(candidate);
        return candidate;
    }

    public Candidate registerCandidate(String name, String email, String password, double cgpa)
            throws InvalidInputException {
        return registerCandidate(name, email, password, "", "Undergraduate", cgpa, 0, new ArrayList<String>());
    }

    public Recruiter registerRecruiter(String name, String email, String password,
                                       String companyName, String department, String contactNumber)
            throws InvalidInputException {

        validateCommon(name, email, password);

        if (!InputValidator.isNonEmpty(companyName)) {
            throw new InvalidInputException("Company name cannot be blank.");
        }

        String userId = "REC-" + recruiterCounter++;
        Recruiter recruiter = new Recruiter(userId, name.trim(), email.trim().toLowerCase(),
                password, companyName.trim(),
                (department != null ? department.trim() : "HR"),
                contactNumber);

        saveUser(recruiter);
        return recruiter;
    }

    public Admin registerAdmin(String name, String email, String password)
            throws InvalidInputException {

        validateCommon(name, email, password);

        String userId = "ADM-" + adminCounter++;
        Admin admin = new Admin(userId, name.trim(), email.trim().toLowerCase(), password);
        saveUser(admin);
        return admin;
    }

    /**
     * Authenticates user, checks deactivation status, and logs every login attempt.
     */
    @Override
    public User login(String email, String password)
            throws UserNotFoundException, InvalidInputException, AccountDeactivatedException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(email) || !InputValidator.isNonEmpty(password)) {
            throw new InvalidInputException("Email and password are required.");
        }

        String cleanEmail = email.trim().toLowerCase();
        User user = usersByEmail.get(cleanEmail);

        if (user == null) {
            recordLoginAttempt(null, "Unknown", cleanEmail, "UNKNOWN", false, "Account not found");
            throw new UserNotFoundException("No account found with email: " + email);
        }

        if (!user.isActive()) {
            recordLoginAttempt(user.getUserId(), user.getName(), cleanEmail, user.getRole(), false, "Blocked: Account deactivated");
            throw new AccountDeactivatedException("Your account (" + user.getUserId() + ") has been deactivated by an Administrator.");
        }

        if (!user.checkPassword(password)) {
            recordLoginAttempt(user.getUserId(), user.getName(), cleanEmail, user.getRole(), false, "Incorrect password");
            throw new UserNotFoundException("Incorrect password for account: " + email);
        }

        // Upgrade legacy plain-text passwords cleanly on successful login
        if (!PasswordHasher.isHashed(user.getPassword())) {
            user.setPassword(password);
        }

        recordLoginAttempt(user.getUserId(), user.getName(), cleanEmail, user.getRole(), true, "Login successful");
        return user;
    }

    public User loginWithRole(String email, String password, String requiredRole)
            throws UserNotFoundException, InvalidInputException, AccountDeactivatedException, AuthenticationException {
        User user = login(email, password);
        if (requiredRole != null && !requiredRole.equalsIgnoreCase(user.getRole())) {
            throw new AuthenticationException("Access denied: This portal requires a " + requiredRole + " account.");
        }
        return user;
    }

    private void recordLoginAttempt(String userId, String userName, String email, String role,
                                    boolean success, String statusNote) {
        ensureCollectionsInitialized();
        loginHistory.add(new LoginRecord(userId, userName, email, role, success, statusNote));
    }

    @Override
    public void updatePassword(String userId, String oldPassword, String newPassword)
            throws UserNotFoundException, InvalidInputException, AuthenticationException {
        User user = getUserById(userId);
        if (user == null) {
            throw new UserNotFoundException("User ID not found: " + userId);
        }
        if (!user.checkPassword(oldPassword)) {
            throw new AuthenticationException("Current password is incorrect.");
        }
        if (!InputValidator.isStrongNewPassword(newPassword)) {
            throw new InvalidInputException("New password must be at least 6 characters long with no spaces.");
        }
        if (oldPassword.equals(newPassword)) {
            throw new InvalidInputException("New password cannot be the same as the old password.");
        }
        user.setPassword(newPassword);
    }

    @Override
    public boolean deactivateAccount(String userId) {
        User user = getUserById(userId);
        if (user == null || "ADMIN".equalsIgnoreCase(user.getRole())) {
            return false; // Prevent deactivating primary admin self-lockout
        }
        user.setActive(false);
        return true;
    }

    @Override
    public boolean reactivateAccount(String userId) {
        User user = getUserById(userId);
        if (user == null) {
            return false;
        }
        user.setActive(true);
        return true;
    }

    // Search users by partial name (Generics + Lambda)
    public ArrayList<User> searchUsersByName(String nameQuery) {
        if (!InputValidator.isNonEmpty(nameQuery)) {
            return getAllUsers();
        }
        String q = nameQuery.trim().toLowerCase();
        return GenericRepository.filterList(usersById.values(),
                u -> u.getName() != null && u.getName().toLowerCase().contains(q));
    }

    // Search user by exact or partial email
    public ArrayList<User> searchUsersByEmail(String emailQuery) {
        if (!InputValidator.isNonEmpty(emailQuery)) {
            return getAllUsers();
        }
        String q = emailQuery.trim().toLowerCase();
        return GenericRepository.filterList(usersById.values(),
                u -> u.getEmail() != null && u.getEmail().toLowerCase().contains(q));
    }

    // Search users by role (CANDIDATE, RECRUITER, ADMIN)
    public ArrayList<User> searchUsersByRole(String roleQuery) {
        if (!InputValidator.isNonEmpty(roleQuery)) {
            return getAllUsers();
        }
        String q = roleQuery.trim().toUpperCase();
        return GenericRepository.filterList(usersById.values(),
                u -> u.getRole() != null && u.getRole().equalsIgnoreCase(q));
    }

    public User getUserById(String userId) {
        if (userId == null) return null;
        return usersById.get(userId.trim().toUpperCase());
    }

    public User getUserByEmail(String email) {
        if (email == null) return null;
        return usersByEmail.get(email.trim().toLowerCase());
    }

    public boolean isEmailRegistered(String email) {
        ensureCollectionsInitialized();
        if (email == null) return false;
        String key = email.trim().toLowerCase();
        return registeredEmails.contains(key) || usersByEmail.containsKey(key);
    }

    public ArrayList<User> getAllUsers() {
        return new ArrayList<User>(usersById.values());
    }

    public ArrayList<Candidate> getCandidates() {
        ArrayList<Candidate> list = new ArrayList<Candidate>();
        for (User u : usersById.values()) {
            if (u instanceof Candidate) {
                list.add((Candidate) u);
            }
        }
        return list;
    }

    public ArrayList<Recruiter> getRecruiters() {
        ArrayList<Recruiter> list = new ArrayList<Recruiter>();
        for (User u : usersById.values()) {
            if (u instanceof Recruiter) {
                list.add((Recruiter) u);
            }
        }
        return list;
    }

    public ArrayList<LoginRecord> getLoginHistory() {
        ensureCollectionsInitialized();
        return new ArrayList<LoginRecord>(loginHistory);
    }

    public void restoreLoginHistory(Collection<LoginRecord> records) {
        ensureCollectionsInitialized();
        loginHistory.clear();
        if (records != null) {
            loginHistory.addAll(records);
        }
    }

    public void restoreUsers(Collection<User> loadedUsers) {
        ensureCollectionsInitialized();
        usersByEmail.clear();
        usersById.clear();
        registeredEmails.clear();
        if (loadedUsers == null) return;

        for (User u : loadedUsers) {
            // Ensure legacy unhashed passwords get hashed cleanly on restore
            if (!PasswordHasher.isHashed(u.getPassword())) {
                u.setPassword(u.getPassword());
            }
            saveUser(u);
            try {
                String[] parts = u.getUserId().split("-");
                if (parts.length == 2) {
                    int idNum = Integer.parseInt(parts[1]);
                    if (u instanceof Candidate && idNum >= candidateCounter) {
                        candidateCounter = idNum + 1;
                    } else if (u instanceof Recruiter && idNum >= recruiterCounter) {
                        recruiterCounter = idNum + 1;
                    } else if (u instanceof Admin && idNum >= adminCounter) {
                        adminCounter = idNum + 1;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
