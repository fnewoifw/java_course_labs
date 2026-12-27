package space.cosmocats.marketplace.shared.security;

/**
 * Who may call a service method, as {@code @PreAuthorize} expressions.
 * USER is any signed-in space cat (buyer), ADMIN runs the marketplace.
 */
public final class Access {

    public static final String USER = "hasAnyRole('USER', 'ADMIN')";
    public static final String ADMIN = "hasRole('ADMIN')";

    private Access() {
    }
}
