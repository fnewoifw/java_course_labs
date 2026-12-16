package space.cosmocats.marketplace.catalog.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Objects;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/** {@code ?page=0&size=20}. Both are optional; out-of-range values are reported as 400 with the parameter name. */
public record PageParams(
        @Min(value = 0, message = "must not be negative")
        Integer page,

        @Min(value = 1, message = "must be between 1 and " + PageSpec.MAX_SIZE)
        @Max(value = PageSpec.MAX_SIZE, message = "must be between 1 and " + PageSpec.MAX_SIZE)
        Integer size
) {
    public static final int DEFAULT_SIZE = 20;

    public PageSpec toSpec() {
        return new PageSpec(Objects.requireNonNullElse(page, 0), Objects.requireNonNullElse(size, DEFAULT_SIZE));
    }
}
