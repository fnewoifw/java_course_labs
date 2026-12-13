package space.cosmocats.marketplace.shared.domain;

/** A resource looked up by id does not exist. The API answers with 404. */
public class ResourceNotFoundException extends RuntimeException {

    private final String resource;
    private final Object id;

    public ResourceNotFoundException(String resource, Object id) {
        super("%s '%s' does not exist.".formatted(resource, id));
        this.resource = resource;
        this.id = id;
    }

    public String resource() {
        return resource;
    }

    public Object id() {
        return id;
    }
}
