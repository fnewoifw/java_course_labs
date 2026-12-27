package space.cosmocats.marketplace.support;

/**
 * Prints a token for trying the API by hand while WireMock (docker compose) serves the dev JWKS:
 * <pre>
 *   ./gradlew devToken -Proles=ADMIN
 *   curl -H "Authorization: Bearer &lt;token&gt;" localhost:8080/api/products
 * </pre>
 * Arguments: roles separated by commas (USER, ADMIN), then the subject.
 */
public final class DevTokenPrinter {

    private DevTokenPrinter() {
    }

    public static void main(String[] args) {
        String[] roles = args.length > 0 ? args[0].split(",") : new String[] {"USER"};
        String subject = args.length > 1 ? args[1] : "dev-cat";
        System.out.println(TestJwts.token(subject, roles));
    }
}
