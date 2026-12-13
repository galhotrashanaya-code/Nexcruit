package auth;

import exceptions.AccountInactiveException;
import exceptions.DuplicateEmailException;
import exceptions.InvalidInputException;
import exceptions.UserNotFoundException;
import utils.InputValidator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Manages authentication, registration, password updates, user administration,
 * and login activity tracking for Nexcruit.
 */
public class AuthManager implements Authenticatable, Serializable {
    private static final long serialVersionUID = 1L;

    private HashMap<String, User> usersByEmail;
    private HashMap<String, User> usersById;
    private HashSet<String> registeredEmails;
    private HashSet<String> allowedRoles;
    private ArrayList<LoginRecord> loginHistory;
    private HashMap<String, Integer> failedLoginAttempts;

    private int candidateCounter;
    private int recruiterCounter;
    private int adminCounter;
    private int loginRecordCounter;

    public AuthManager() {
        this.usersByEmail = new HashMap<String, User>();
        this.usersById = new HashMap<String, User>();
        this.registeredEmails = new HashSet<String>();
        this.allowedRoles = new HashSet<String>();
        this.allowedRoles.add("CANDIDATE");
        this.allowedRoles.add("RECRUITER");
        this.allowedRoles.add("ADMIN");
        this.loginHistory = new ArrayList<LoginRecord>();
        this.failedLoginAttempts = new HashMap<String, Integer>();
        this.candidateCounter = 101;
        this.recruiterCounter = 101;
        this.adminCounter = 101;
        this.loginRecordCounter = 101;
    }

    private void ensureCollectionsInitialized() {
        if (usersByEmail == null) usersByEmail = new HashMap<String, User>();
        if (usersById == null) usersById = new HashMap<String, User>();
        if (registeredEmails == null) registeredEmails = new HashSet<String>();
        if (allowedRoles == null) {
            allowedRoles = new HashSet<String>();
            allowedRoles.add("CANDIDATE");
            allowedRoles.add("RECRUITER");
            allowedRoles.add("ADMIN");
        }
        if (loginHistory == null) loginHistory = new ArrayList<LoginRecord>();
        if (failedLoginAttempts == null) failedLoginAttempts = new HashMap<String, Integer>();
    }

    private void validateCommon(String name, String email, String password) throws InvalidInputException {
        ensureCollectionsInitialized();
        if (!InputValidator.isValidName(name)) {
            throw new InvalidInputException("Name must be at least 2 characters and contain valid letters.");
        }
        if (!InputValidator.isValidEmail(email)) {
            throw new InvalidInputException("Invalid email format provided: " + email);
        }
        if (!InputValidator.isValidPassword(password)) {
            throw new InvalidInputException("Password must be at least 4 characters long and contain no spaces.");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (registeredEmails.contains(cleanEmail) || usersByEmail.containsKey(cleanEmail)) {
            throw new DuplicateEmailException("An account with email " + cleanEmail + " already exists.");
        }
    }

    private void saveUser(User user) {
        ensureCollectionsInitialized();
        String cleanEmail = user.getEmail().trim().toLowerCase();
        usersByEmail.put(cleanEmail, user);
        usersById.put(user.getUserId().trim().toUpperCase(), user);
        registeredEmails.add(cleanEmail);
    }

    public Candidate registerCandidate(String name, String email, String password,
                                       String phone, String education, double cgpa,
                                       int experienceYears, ArrayList<String> skills)
            throws InvalidInputException {

        validateCommon(name, email, password);

        if (!InputValidator.isValidPhone(phone)) {
            throw new InvalidInputException("Phone number must contain 7 to 15 digits.");
        }
        if (!InputValidator.isNonEmpty(education)) {
            throw new InvalidInputException("Education / qualification cannot be empty.");
        }
        if (!InputValidator.isValidCgpa(cgpa)) {
            throw new InvalidInputException("CGPA must be between 0.0 and 10.0.");
        }
        if (!InputValidator.isValidExperience(experienceYears)) {
            throw new InvalidInputException("Experience must be between 0 and 50 years.");
        }

        String userId = "CAN-" + candidateCounter;
        candidateCounter++;

        String cleanPhone = (phone != null) ? phone.trim() : "";
        Candidate candidate = new Candidate(userId, name.trim(), email.trim().toLowerCase(),
                password, cleanPhone, education.trim(), cgpa, experienceYears, skills);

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
        if (!InputValidator.isNonEmpty(department)) {
            throw new InvalidInputException("Department cannot be blank.");
        }
        if (!InputValidator.isValidPhone(contactNumber)) {
            throw new InvalidInputException("Contact number must contain 7 to 15 digits.");
        }

        String userId = "REC-" + recruiterCounter;
        recruiterCounter++;

        String cleanContact = (contactNumber != null) ? contactNumber.trim() : "";
        Recruiter recruiter = new Recruiter(userId, name.trim(), email.trim().toLowerCase(),
                password, companyName.trim(), department.trim(), cleanContact);

        saveUser(recruiter);
        return recruiter;
    }

    public Admin registerAdmin(String name, String email, String password)
            throws InvalidInputException {

        validateCommon(name, email, password);

        String userId = "ADM-" + adminCounter;
        adminCounter++;

        Admin admin = new Admin(userId, name.trim(), email.trim().toLowerCase(), password);
        saveUser(admin);
        return admin;
    }

    @Override
    public User login(String email, String password)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException {
        return authenticate(email, password, false);
    }

    @Override
    public Admin adminLogin(String email, String password)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException {
        User user = authenticate(email, password, true);
        return (Admin) user;
    }

    private User authenticate(String email, String password, boolean adminOnly)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(email) || !InputValidator.isNonEmpty(password)) {
            if (InputValidator.isNonEmpty(email)) {
                recordLoginFailure("N/A", email.trim().toLowerCase(), "UNKNOWN", "Empty password provided");
            }
            throw new InvalidInputException("Email and password are required.");
        }

        String cleanEmail = email.trim().toLowerCase();
        User user = usersByEmail.get(cleanEmail);

        if (user == null) {
            recordLoginFailure("N/A", cleanEmail, adminOnly ? "ADMIN" : "UNKNOWN", "Account not found");
            throw new UserNotFoundException("No account found with email: " + cleanEmail);
        }

        if (!user.checkPassword(password)) {
            recordLoginFailure(user.getUserId(), cleanEmail, user.getRole(), "Incorrect password");
            throw new UserNotFoundException("Incorrect password for account: " + cleanEmail);
        }

        if (!user.isActive()) {
            recordLoginFailure(user.getUserId(), cleanEmail, user.getRole(), "Login blocked - account is deactivated");
            throw new AccountInactiveException("Your account (" + user.getUserId() + ") is currently deactivated. Please contact the system administrator.");
        }

        if (adminOnly && !(user instanceof Admin)) {
            recordLoginFailure(user.getUserId(), cleanEmail, user.getRole(), "Unauthorized access to Admin Portal");
            throw new InvalidInputException("Access denied: This login portal is restricted to Administrators.");
        }

        failedLoginAttempts.remove(cleanEmail);
        recordLoginSuccess(user);
        return user;
    }

    private void recordLoginSuccess(User user) {
        String recId = "LOG-" + loginRecordCounter++;
        loginHistory.add(new LoginRecord(
                recId,
                user.getUserId(),
                user.getEmail(),
                user.getRole(),
                true,
                "Login successful"
        ));
    }

    private void recordLoginFailure(String userId, String email, String role, String reason) {
        String recId = "LOG-" + loginRecordCounter++;
        Integer previousCount = failedLoginAttempts.get(email);
        int updatedCount = (previousCount == null ? 0 : previousCount.intValue()) + 1;
        failedLoginAttempts.put(email, Integer.valueOf(updatedCount));

        loginHistory.add(new LoginRecord(
                recId,
                userId,
                email,
                role,
                false,
                reason + " (Failed attempt #" + updatedCount + ")"
        ));
    }

    @Override
    public boolean updatePassword(String email, String oldPassword, String newPassword)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(email) || !InputValidator.isNonEmpty(oldPassword)) {
            throw new InvalidInputException("Email and current password are required.");
        }

        String cleanEmail = email.trim().toLowerCase();
        User user = usersByEmail.get(cleanEmail);
        if (user == null) {
            throw new UserNotFoundException("No account found with email: " + cleanEmail);
        }

        if (!user.isActive()) {
            throw new AccountInactiveException("Account (" + user.getUserId() + ") is deactivated. Contact an administrator to reactivate it.");
        }

        if (!user.checkPassword(oldPassword)) {
            throw new InvalidInputException("Current password is incorrect.");
        }

        String validationError = InputValidator.validateNewPassword(newPassword);
        if (validationError != null) {
            throw new InvalidInputException(validationError);
        }

        if (oldPassword.equals(newPassword)) {
            throw new InvalidInputException("New password must be different from your current password.");
        }

        user.setPassword(newPassword);
        return true;
    }

    @Override
    public User getUserById(String userId) {
        ensureCollectionsInitialized();
        if (userId == null) return null;
        return usersById.get(userId.trim().toUpperCase());
    }

    @Override
    public User getUserByEmail(String email) {
        ensureCollectionsInitialized();
        if (email == null) return null;
        return usersByEmail.get(email.trim().toLowerCase());
    }

    public User findUserByIdOrEmail(String identifier) {
        if (!InputValidator.isNonEmpty(identifier)) {
            return null;
        }
        User byId = getUserById(identifier);
        if (byId != null) {
            return byId;
        }
        return getUserByEmail(identifier);
    }

    @Override
    public boolean isEmailRegistered(String email) {
        ensureCollectionsInitialized();
        if (email == null) return false;
        String cleanEmail = email.trim().toLowerCase();
        return registeredEmails.contains(cleanEmail) || usersByEmail.containsKey(cleanEmail);
    }

    @Override
    public ArrayList<User> getAllUsers() {
        ensureCollectionsInitialized();
        return new ArrayList<User>(usersById.values());
    }

    /**
     * Generic helper using bounded type parameter to filter users by subclass type.
     */
    public <T extends User> ArrayList<T> getUsersByType(Class<T> userType) {
        ensureCollectionsInitialized();
        ArrayList<T> list = new ArrayList<T>();
        if (userType == null) {
            return list;
        }
        for (User u : usersById.values()) {
            if (userType.isInstance(u)) {
                list.add(userType.cast(u));
            }
        }
        return list;
    }

    public ArrayList<Candidate> getCandidates() {
        return getUsersByType(Candidate.class);
    }

    public ArrayList<Recruiter> getRecruiters() {
        return getUsersByType(Recruiter.class);
    }

    public ArrayList<Admin> getAdmins() {
        return getUsersByType(Admin.class);
    }

    public ArrayList<User> searchUsersByName(String nameQuery) {
        ensureCollectionsInitialized();
        ArrayList<User> matches = new ArrayList<User>();
        if (!InputValidator.isNonEmpty(nameQuery)) {
            return matches;
        }
        String needle = nameQuery.trim().toLowerCase();
        for (User u : usersById.values()) {
            if (u.getName() != null && u.getName().toLowerCase().contains(needle)) {
                matches.add(u);
            }
        }
        return matches;
    }

    public ArrayList<User> searchUsersByEmail(String emailQuery) {
        ensureCollectionsInitialized();
        ArrayList<User> matches = new ArrayList<User>();
        if (!InputValidator.isNonEmpty(emailQuery)) {
            return matches;
        }
        String needle = emailQuery.trim().toLowerCase();
        for (User u : usersById.values()) {
            if (u.getEmail() != null && u.getEmail().toLowerCase().contains(needle)) {
                matches.add(u);
            }
        }
        return matches;
    }

    public ArrayList<User> searchUsersByRole(String role) throws InvalidInputException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(role)) {
            throw new InvalidInputException("Role filter cannot be empty.");
        }
        String cleanRole = role.trim().toUpperCase();
        if (!allowedRoles.contains(cleanRole)) {
            throw new InvalidInputException("Invalid role: " + role + ". Allowed roles: CANDIDATE, RECRUITER, ADMIN.");
        }
        ArrayList<User> matches = new ArrayList<User>();
        for (User u : usersById.values()) {
            if (cleanRole.equalsIgnoreCase(u.getRole())) {
                matches.add(u);
            }
        }
        return matches;
    }

    public ArrayList<User> searchUsers(String keyword, String roleFilter) throws InvalidInputException {
        ensureCollectionsInitialized();
        String cleanRole = (roleFilter != null && !roleFilter.trim().isEmpty())
                ? roleFilter.trim().toUpperCase()
                : null;
        if (cleanRole != null && !allowedRoles.contains(cleanRole)) {
            throw new InvalidInputException("Invalid role filter: " + roleFilter);
        }

        String needle = (keyword != null) ? keyword.trim().toLowerCase() : "";
        ArrayList<User> matches = new ArrayList<User>();
        for (User u : usersById.values()) {
            boolean roleMatch = (cleanRole == null) || cleanRole.equalsIgnoreCase(u.getRole());
            boolean textMatch = needle.isEmpty()
                    || (u.getName() != null && u.getName().toLowerCase().contains(needle))
                    || (u.getEmail() != null && u.getEmail().toLowerCase().contains(needle))
                    || (u.getUserId() != null && u.getUserId().toLowerCase().contains(needle));
            if (roleMatch && textMatch) {
                matches.add(u);
            }
        }
        return matches;
    }

    @Override
    public boolean deactivateUser(String userIdOrEmail, String actingAdminId)
            throws UserNotFoundException, InvalidInputException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(userIdOrEmail)) {
            throw new InvalidInputException("User ID or Email is required.");
        }
        User target = findUserByIdOrEmail(userIdOrEmail);
        if (target == null) {
            throw new UserNotFoundException("User not found: " + userIdOrEmail);
        }
        if (actingAdminId != null && target.getUserId().equalsIgnoreCase(actingAdminId.trim())) {
            throw new InvalidInputException("Administrators cannot deactivate their own active session account.");
        }
        if (!target.isActive()) {
            throw new InvalidInputException("User account " + target.getUserId() + " is already deactivated.");
        }
        target.setActive(false);
        return true;
    }

    @Override
    public boolean reactivateUser(String userIdOrEmail)
            throws UserNotFoundException, InvalidInputException {
        ensureCollectionsInitialized();
        if (!InputValidator.isNonEmpty(userIdOrEmail)) {
            throw new InvalidInputException("User ID or Email is required.");
        }
        User target = findUserByIdOrEmail(userIdOrEmail);
        if (target == null) {
            throw new UserNotFoundException("User not found: " + userIdOrEmail);
        }
        if (target.isActive()) {
            throw new InvalidInputException("User account " + target.getUserId() + " is already active.");
        }
        target.setActive(true);
        return true;
    }

    public int getTotalUserCount() {
        ensureCollectionsInitialized();
        return usersById.size();
    }

    public int getActiveUserCount() {
        ensureCollectionsInitialized();
        int count = 0;
        for (User u : usersById.values()) {
            if (u.isActive()) count++;
        }
        return count;
    }

    public int getInactiveUserCount() {
        return getTotalUserCount() - getActiveUserCount();
    }

    public HashMap<String, Integer> getUserRoleCounts() {
        ensureCollectionsInitialized();
        HashMap<String, Integer> counts = new HashMap<String, Integer>();
        counts.put("CANDIDATE", Integer.valueOf(0));
        counts.put("RECRUITER", Integer.valueOf(0));
        counts.put("ADMIN", Integer.valueOf(0));

        for (User u : usersById.values()) {
            String role = (u.getRole() != null) ? u.getRole().toUpperCase() : "OTHER";
            Integer current = counts.get(role);
            counts.put(role, Integer.valueOf((current == null ? 0 : current.intValue()) + 1));
        }
        return counts;
    }

    public int getFailedLoginAttempts(String email) {
        ensureCollectionsInitialized();
        if (email == null) return 0;
        Integer count = failedLoginAttempts.get(email.trim().toLowerCase());
        return (count != null) ? count.intValue() : 0;
    }

    @Override
    public ArrayList<LoginRecord> getLoginHistory() {
        ensureCollectionsInitialized();
        return new ArrayList<LoginRecord>(loginHistory);
    }

    public ArrayList<LoginRecord> getLoginHistoryByUsername(String email) {
        ensureCollectionsInitialized();
        ArrayList<LoginRecord> filtered = new ArrayList<LoginRecord>();
        if (!InputValidator.isNonEmpty(email)) {
            return filtered;
        }
        String needle = email.trim().toLowerCase();
        for (LoginRecord record : loginHistory) {
            if (record.getUsername().toLowerCase().contains(needle)) {
                filtered.add(record);
            }
        }
        return filtered;
    }

    /**
     * Builds a formatted summary of all users using StringBuilder (never includes passwords).
     */
    public String buildUserSummaryReport() {
        ensureCollectionsInitialized();
        StringBuilder sb = new StringBuilder();
        HashMap<String, Integer> roleCounts = getUserRoleCounts();
        sb.append("Total Registered Users: ").append(getTotalUserCount())
          .append(" (Candidates: ").append(roleCounts.get("CANDIDATE"))
          .append(" | Recruiters: ").append(roleCounts.get("RECRUITER"))
          .append(" | Admins: ").append(roleCounts.get("ADMIN")).append(")\n");
        sb.append("Account Status        : Active: ").append(getActiveUserCount())
          .append(" | Inactive: ").append(getInactiveUserCount()).append("\n");
        return sb.toString();
    }

    /**
     * Builds a formatted login history report using StringBuilder (never includes passwords).
     */
    public String buildLoginHistoryReport() {
        ensureCollectionsInitialized();
        if (loginHistory.isEmpty()) {
            return "No login activity recorded yet.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-9s | %-19s | %-8s | %-24s | %-10s | %-7s | %s%n",
                "Log ID", "Date & Time", "User ID", "Username (Email)", "Role", "Status", "Details"));
        sb.append("--------------------------------------------------------------------------------------------------------\n");
        for (int i = loginHistory.size() - 1; i >= 0; i--) {
            sb.append(loginHistory.get(i).toFormattedSummary()).append("\n");
        }
        return sb.toString();
    }

    public void restoreUsers(Collection<User> loadedUsers) {
        ensureCollectionsInitialized();
        usersByEmail.clear();
        usersById.clear();
        registeredEmails.clear();
        if (loadedUsers == null) return;

        for (User u : loadedUsers) {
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

    public void restoreLoginHistory(Collection<LoginRecord> loadedHistory) {
        ensureCollectionsInitialized();
        loginHistory.clear();
        if (loadedHistory == null) return;

        for (LoginRecord record : loadedHistory) {
            if (record != null) {
                loginHistory.add(record);
                try {
                    String[] parts = record.getRecordId().split("-");
                    if (parts.length == 2) {
                        int num = Integer.parseInt(parts[1]);
                        if (num >= loginRecordCounter) {
                            loginRecordCounter = num + 1;
                        }
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }
}
