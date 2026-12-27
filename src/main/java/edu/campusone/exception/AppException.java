package edu.campusone.exception;

/**
 * Application-level exception used for validation failures and friendly
 * database error messages. Keeping one unchecked exception makes the GUI
 * layer simple while still allowing every action to be wrapped in try-catch.
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
