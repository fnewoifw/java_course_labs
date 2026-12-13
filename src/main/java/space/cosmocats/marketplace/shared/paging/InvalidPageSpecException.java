package space.cosmocats.marketplace.shared.paging;

/** A page number or size outside the allowed range. The API answers with 400, like any other invalid parameter. */
public class InvalidPageSpecException extends RuntimeException {

    private final String parameter;

    public InvalidPageSpecException(String parameter, String message) {
        super(message);
        this.parameter = parameter;
    }

    public String parameter() {
        return parameter;
    }
}
