package space.cosmocats.marketplace.shared.integration;

/**
 * A third-party service we depend on is down, too slow or answered with something we cannot use.
 * The API answers with 502; the details stay in the log.
 */
public class ExternalServiceException extends RuntimeException {

    private final String service;

    public ExternalServiceException(String service, String message, Throwable cause) {
        super(message, cause);
        this.service = service;
    }

    public ExternalServiceException(String service, String message) {
        this(service, message, null);
    }

    public String service() {
        return service;
    }
}
