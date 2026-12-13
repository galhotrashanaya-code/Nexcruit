package auth;

import exceptions.AccountDeactivatedException;
import exceptions.AuthenticationException;
import exceptions.InvalidInputException;
import exceptions.UserNotFoundException;

/**
 * Interface defining authentication and password security contract for Module 1.
 * Concept used: Abstraction and Java Interface.
 */
public interface Authenticatable {

    User login(String email, String password)
            throws UserNotFoundException, InvalidInputException, AccountDeactivatedException;

    void updatePassword(String userId, String oldPassword, String newPassword)
            throws UserNotFoundException, InvalidInputException, AuthenticationException;

    boolean deactivateAccount(String userId);

    boolean reactivateAccount(String userId);
}
