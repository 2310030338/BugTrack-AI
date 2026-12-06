package BugTrack.exception;

/**
 * Exception thrown when attempting to create or update a resource with a duplicate unique field.
 */
public class DuplicateResourceException extends IllegalArgumentException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
