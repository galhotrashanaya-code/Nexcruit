package auth;

import exceptions.AccountInactiveException;
import exceptions.InvalidInputException;
import exceptions.UserNotFoundException;

import java.util.ArrayList;

/**
 * Interface defining the authentication and user-management contract for Nexcruit.
 */
public interface Authenticatable {

    User login(String email, String password)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException;

    Admin adminLogin(String email, String password)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException;

    boolean updatePassword(String email, String oldPassword, String newPassword)
            throws UserNotFoundException, InvalidInputException, AccountInactiveException;

    boolean isEmailRegistered(String email);

    User getUserById(String userId);

    User getUserByEmail(String email);

    ArrayList<User> getAllUsers();

    boolean deactivateUser(String userIdOrEmail, String actingAdminId)
            throws UserNotFoundException, InvalidInputException;

    boolean reactivateUser(String userIdOrEmail)
            throws UserNotFoundException, InvalidInputException;

    ArrayList<LoginRecord> getLoginHistory();
}
