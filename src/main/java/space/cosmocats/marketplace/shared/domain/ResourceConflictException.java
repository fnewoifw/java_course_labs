package space.cosmocats.marketplace.shared.domain;

/**
 * The request clashes with data that already exists: a name that must be unique is taken,
 * or something still points to the resource being deleted. The API answers with 409.
 */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }
}
