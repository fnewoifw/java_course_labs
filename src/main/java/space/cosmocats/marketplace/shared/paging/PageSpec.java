package space.cosmocats.marketplace.shared.paging;

/** Zero-based page number and page size. Cannot exist in an invalid state. */
public record PageSpec(int number, int size) {

    public static final int MAX_SIZE = 100;

    public PageSpec {
        if (number < 0) {
            throw new InvalidPageSpecException("page", "must not be negative");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidPageSpecException("size", "must be between 1 and " + MAX_SIZE);
        }
    }

    public long offset() {
        return (long) number * size;
    }
}
