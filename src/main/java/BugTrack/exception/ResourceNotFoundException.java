package BugTrack.exception;

/**
 * Exception thrown when a requested domain resource cannot be found.
 * Extends {@link IllegalArgumentException} for compatibility with existing service contracts.
 */
public class ResourceNotFoundException extends IllegalArgumentException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
